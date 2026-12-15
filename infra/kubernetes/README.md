# NBank в Kubernetes

Учебное окружение QAAuto на Windows 10. Helm устанавливает шесть компонентов NBank в пространство имён `default` локального кластера Minikube. Релиз называется `nbank`.

**Результат проверки 15 декабря 2026 года.** В совместном прогоне прошли 64 теста (39 API и 25 UI). Сценарии `TransferWithFraudCheckTest` исключены. При ручном масштабировании Frontend число готовых реплик выросло с 1 до 3.

## Запуск из корня QAAuto

Понадобятся Docker Desktop в режиме Linux containers, Minikube, kubectl, Helm, Git Bash с curl и PowerShell. Для автотестов нужны JDK 21 и Maven. На первом запуске нужен доступ к реестрам образов или локальные копии образов.

1. Запустите Docker Desktop. Освободите порты 3000, 4111, 4444, 5433 и 8080, если их занимают Docker Compose или прежние процессы `kubectl port-forward`.
2. В Git Bash выполните команды ниже. Оставьте терминал открытым до завершения тестов.

```bash
bash -n infra/kubernetes/restart_kube.sh
bash infra/kubernetes/restart_kube.sh
```

[Скрипт запуска](restart_kube.sh) проверяет [Helm Chart](nbank-chart/Chart.yaml), запускает Minikube при необходимости и подготавливает браузерные образы в Docker на ноде. Затем он устанавливает или обновляет релиз, перезапускает Selenoid, ждёт готовности Deployment и открывает пять локальных портов. В конце скрипт создаёт и закрывает проверочную сессию Chrome. Повторный запуск прервёт активные сессии Selenoid.

3. В отдельном PowerShell убедитесь, что текущий контекст — `minikube`, а пространство имён — `default`. При необходимости добавляйте к kubectl параметры `--context=minikube -n default`.

```powershell
kubectl config current-context
helm list --kube-context minikube -n default
kubectl get deployments
kubectl get pods -A -o wide
kubectl get svc -o wide
kubectl get endpointslices -o wide
```

**Остановка.** После тестов нажмите Ctrl+C в Git Bash. Скрипт завершит свои пробросы портов. Кластер и релиз останутся на месте. Для остановки самого кластера используйте `minikube stop`.

## Сервисы и порты

Значения взяты из [вывода kubectl get svc](results/services.txt). Порт Service доступен внутри кластера. NodePort выделяется на ноде и может измениться при пересоздании Service. Локальные порты открывает `kubectl port-forward`.

| Service | Тип | Порт Service / targetPort | NodePort | Доступ с Windows |
|---|---|---:|---:|---|
| backend | NodePort | 4111 / 4111 | 31431 | [Swagger UI](http://localhost:4111/swagger-ui/index.html) |
| frontend | ClusterIP | 80 / 80 | — | [Через Nginx](http://localhost:3000), напрямую на 3001 по отдельной команде |
| nginx | ClusterIP | 80 / 80 | — | [NBank](http://localhost:3000) |
| postgres | ClusterIP | 5432 / 5432 | — | JDBC через `localhost:5433` |
| selenoid | ClusterIP | 4444 / 4444 | — | [Статус браузеров](http://localhost:4444/status) |
| selenoid-ui | ClusterIP | 8080 / 8080 | — | [Selenoid UI](http://localhost:8080) |

Системный Service `kubernetes` на порту 443 предоставляет API кластера. Он не входит в релиз NBank.

### Проброс вручную

Вместо автоматических пробросов можно выполнить каждую команду в отдельной вкладке. Для прямой проверки Frontend при работающем скрипте достаточно последней команды. В ходе практики прямой доступ также проверялся на порту 3000 до переключения этого порта на Nginx.

```powershell
kubectl port-forward svc/backend 4111:4111
kubectl port-forward svc/postgres 5433:5432
kubectl port-forward svc/nginx 3000:80
kubectl port-forward svc/selenoid 4444:4444
kubectl port-forward svc/selenoid-ui 8080:8080
kubectl port-forward svc/frontend 3001:80
```

На [прямом адресе Frontend](http://localhost:3001) проверяется загрузка страницы. Для авторизации используйте Nginx на порту 3000. Он направляет запросы к страницам и статике на `frontend:80`, а запросы к `/api/` на `backend:4111`. Backend подключается к `postgres:5432/nbank`.

## Конфигурация и хранилище

Параметры образов, портов и реплик находятся в [values.yaml](nbank-chart/values.yaml). Шаблоны ресурсов находятся в [templates](nbank-chart/templates/).

| Ресурс | Назначение |
|---|---|
| ConfigMap `nginx-config` | [nginx.conf](nbank-chart/files/nginx.conf) подключается в `/etc/nginx/nginx.conf` через `subPath`. Изменение контрольной суммы конфигурации обновляет шаблон пода. |
| ConfigMap `selenoid-config` | [browsers.json](nbank-chart/files/browsers.json) задаёт образы, версии, порты и пути WebDriver для Chrome 91, Firefox 89 и Opera 76. |
| Secret `postgres-secret` | Ключ `password` передаётся через `secretKeyRef` в `POSTGRES_PASSWORD` и `SPRING_DATASOURCE_PASSWORD`. Значение в чарте предназначено только для учебной базы. |
| PVC `postgres-pvc` | Запрашивает 1 GiB в режиме ReadWriteOnce. Том монтируется в `/var/lib/postgresql/data`. Замена пода сохраняет данные. Удаление PVC при политике Delete может удалить и данные. |

Init-контейнер `wait-for-postgres` ждёт готовности PostgreSQL через `pg_isready`. Backend проходит HTTP-проверку по `/actuator/health`.

**Особенность локального стенда.** На ноде Minikube поды запускает containerd. Selenoid создаёт браузеры через отдельный Docker на этой же ноде. Скрипт при необходимости снимает блокировку службы Docker и запускает её. Selenoid использует `hostNetwork: true` и сокет `/var/run/docker.sock`. Это даёт поду широкие полномочия на ноде. Конфигурация предназначена для изолированного учебного кластера.

## Проверка приложения и логов

```powershell
Invoke-RestMethod http://localhost:4111/actuator/health
Invoke-RestMethod http://localhost:4444/ping
Invoke-RestMethod http://localhost:4444/status
kubectl exec deployment/nginx -- nginx -t
kubectl exec deployment/postgres -- psql -U postgres -d nbank -c "\dt"
kubectl logs deployment/backend -c wait-for-postgres
foreach ($service in 'backend','frontend','nginx','postgres','selenoid','selenoid-ui') {
    kubectl logs -l "app=$service" --all-containers=true --prefix=true --tail=100
}
```

В сохранённых фрагментах логов поиск по `ERROR|FATAL|Exception|SERVICE_STARTUP_FAILED|Connection refused` не дал совпадений. Проверка охватывает последние 100 строк каждого выбранного контейнера на момент сбора.

[Backend](results/logs/backend.txt) · [Frontend](results/logs/frontend.txt) · [Nginx](results/logs/nginx.txt) · [PostgreSQL](results/logs/postgres.txt) · [Selenoid](results/logs/selenoid.txt) · [Selenoid UI](results/logs/selenoid-ui.txt)

### Запуск 64 тестов

В PowerShell из корня проекта получите актуальный ClusterIP Nginx. Удалённый браузер обращается к этому адресу из Docker-сети ноды. Maven подключается к Selenoid через локальный порт 4444.

```powershell
$nginxIp = kubectl --context=minikube -n default get svc nginx -o jsonpath='{.spec.clusterIP}'
if (-not $nginxIp) { throw "Не удалось получить IP Nginx" }
$env:UIBASEURL = "http://$nginxIp"
mvn clean test "-Dtest=iteration1.api.*Test,iteration2.api.*Test,iteration1.ui.*Test,iteration2.ui.*Test,!iteration1.api.TransferWithFraudCheckTest,!iteration1.api.BaseTest,!iteration2.api.BaseTest,!iteration1.ui.BaseUITest,!iteration2.ui.BaseUITest"
```

## Масштабирование Frontend

```powershell
kubectl get deployment frontend
kubectl get pods -l app=frontend -o wide
kubectl scale deployment frontend --replicas=3
kubectl rollout status deployment/frontend --timeout=120s
kubectl get deployment frontend
kubectl get pods -l app=frontend -o wide
kubectl get endpointslices -l kubernetes.io/service-name=frontend -o wide
```

[Результаты до и после масштабирования](results/scaling.txt) показывают переход с 1/1 на 3/3 готовых реплик. Все три пода работали со статусом Running без перезапусков. EndpointSlice содержал адреса `10.244.0.5`, `10.244.0.11` и `10.244.0.12` на порту 80. Это подтверждает обнаружение реплик сервисом. Распределение запросов между ними отдельно не измерялось.

Команда scale меняет число реплик в кластере. Локальный values.yaml остаётся прежним. Вернуть одну реплику можно командой `kubectl scale deployment frontend --replicas=1`.

## Результаты команд

| Проверка | Сохранённый вывод |
|---|---|
| Кластер и статусы подов | [Ноды](results/nodes.txt), [поды всех пространств имён](results/pods.txt) |
| Реплики и доступность | [Deployment](results/deployments.txt), [ReplicaSet](results/replicasets.txt) |
| Сеть | [Service](results/services.txt), [EndpointSlice](results/endpointslices.txt) |
| Настройки и данные | [ConfigMap](results/configmaps.txt), [метаданные Secret](results/secrets.txt), [PV и PVC](results/storage.txt) |
| Helm | [Релизы](results/helm-list.txt), [история обновлений](results/helm-history.txt) |
