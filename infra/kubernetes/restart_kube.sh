#!/usr/bin/env bash
# QAAuto / infra/kubernetes/restart_kube.sh — Git Bash, LF
set -Eeuo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"
export MSYS_NO_PATHCONV=1
chart=./nbank-chart
services=(postgres backend frontend nginx selenoid selenoid-ui)
routes=(backend:4111:4111 postgres:5433:5432 nginx:3000:80 selenoid:4444:4444 selenoid-ui:8080:8080)
images=(selenoid/vnc:chrome_91.0 selenoid/vnc:firefox_89.0 selenoid/vnc:opera_76.0)
fail() { echo "Ошибка: $*" >&2; exit 1; }
kube() { kubectl --context=minikube --namespace=default "$@"; }
node_cmd() { minikube -p minikube ssh -- "$1"; }
for tool in helm minikube kubectl docker curl; do
  command -v "$tool" >/dev/null || fail "Не найден $tool"
done
helm lint "$chart"
docker info >/dev/null || fail "Запусти Docker Desktop"
for route in "${routes[@]}"; do
  pair=${route#*:}
  port=${pair%:*}
  if (exec 3<>"/dev/tcp/127.0.0.1/$port") 2>/dev/null; then
    fail "Порт $port занят. Проверь старые port-forward и Docker Compose."
  fi
done
work=$(mktemp -d)
pids=()
remote_archive=''
cleanup() {
  trap - EXIT INT TERM
  set +e
  for pid in "${pids[@]}"; do kill "$pid" 2>/dev/null; done
  for pid in "${pids[@]}"; do wait "$pid" 2>/dev/null; done
  if [[ -n "$remote_archive" ]]; then node_cmd "sudo rm -f '$remote_archive'"; fi
  rm -rf -- "$work"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
if ! minikube -p minikube status >/dev/null 2>&1; then
  minikube start -p minikube --driver=docker
fi
kube get nodes
# У браузеров отдельный Docker внутри ноды Minikube.
if ! node_cmd 'sudo docker info >/dev/null' 2>/dev/null; then
  node_cmd 'sudo systemctl unmask docker.service docker.socket && sudo systemctl start docker'
  node_cmd 'sudo docker info >/dev/null'
fi
missing=()
for img in "${images[@]}"; do
  if ! node_cmd "sudo docker image inspect '$img' >/dev/null 2>&1"; then
    docker image inspect "$img" >/dev/null 2>&1 || docker pull "$img"
    missing+=("$img")
  fi
done
if (( ${#missing[@]} )); then
  remote_archive="/tmp/nbank-$$-$RANDOM.tar"
  (
    trap - EXIT
    cd "$work"
    docker save -o browsers.tar "${missing[@]}"
    minikube -p minikube cp browsers.tar "$remote_archive"
  )
  node_cmd "sudo docker load -i '$remote_archive' && sudo rm -f '$remote_archive'"
  remote_archive=''
  rm -f "$work/browsers.tar"
  for img in "${missing[@]}"; do node_cmd "sudo docker image inspect '$img' >/dev/null"; done
fi
helm upgrade --install nbank "$chart" --kube-context minikube --namespace default
# При перезапуске Docker старый pod мог сохранить привязку к прежнему сокету.
# Запускать между прогонами: активные сессии Selenoid прервутся.
kube rollout restart deployment/selenoid
for svc in "${services[@]}"; do
kube rollout status "deployment/$svc" --timeout=6m || {
    kube get pods -o wide
    kube describe pods -l "app=$svc"
    fail "$svc не готов"
  }
done
kube get pods
nginx_ip=$(kube get svc nginx -o jsonpath='{.spec.clusterIP}' | tr -d '\r\n')
[[ $nginx_ip =~ ^[0-9]+(\.[0-9]+){3}$ ]] || fail "У nginx нет IPv4"
export UIBASEURL="http://$nginx_ip"
node_cmd "sudo docker run --rm --entrypoint curl selenoid/vnc:chrome_91.0 -fsS --max-time 10 '$UIBASEURL/' >/dev/null"
for route in "${routes[@]}"; do
  svc=${route%%:*}
  kubectl --context=minikube --namespace=default port-forward --address=127.0.0.1 "svc/$svc" "${route#*:}" >"$work/$svc.log" 2>&1 &
  pids+=("$!")
done
check_processes() {
  for pid in "${pids[@]}"; do
    if ! kill -0 "$pid" 2>/dev/null; then
      cat "$work"/*.log >&2
      fail "Один из port-forward завершился"
    fi
  done
}
for route in "${routes[@]}"; do
  log="$work/${route%%:*}.log"
  for ((i=0;i<60;i++)); do
    check_processes
    if grep -q 'Forwarding from' "$log"; then break; fi
    sleep 1
  done
  grep -q 'Forwarding from' "$log" || { cat "$log"; fail "Таймаут $route"; }
done
for url in 4111/actuator/health 3000/ 4444/ping 4444/status 8080/; do
  curl --noproxy '*' -fsS --max-time 10 "http://127.0.0.1:$url" >/dev/null || fail "$url"
done
# Проверяем полный путь от Selenoid до ChromeDriver.
endpoint=http://127.0.0.1:4444/wd/hub/session
payload='{"capabilities":{"alwaysMatch":{"browserName":"chrome","browserVersion":"91.0"}},"desiredCapabilities":{"browserName":"chrome","version":"91.0"}}'
echo "Проверка сессии Chrome 91..."
reply=$(curl --noproxy '*' -sS --max-time 100 -H 'Content-Type: application/json' --data "$payload" "$endpoint")
sid=$(printf '%s' "$reply" | tr -d '\r\n' | sed -nE 's/.*"sessionId"[[:space:]]*:[[:space:]]*"([a-zA-Z0-9._-]+)".*/\1/p')
if [[ -z "$sid" ]]; then
  printf '%s\n' "$reply" >&2
  kube logs deployment/selenoid --tail=35 >&2 || true
  fail "Chrome не запустился. Сохрани этот вывод до запуска Maven."
fi
curl --noproxy '*' -fsS --max-time 20 -X DELETE "$endpoint/$sid" >/dev/null
echo "Сессия Chrome создана и закрыта."
echo "NBank http://localhost:3000   Selenoid UI http://localhost:8080"
echo "Backend 4111 | PostgreSQL 5433 | Selenoid 4444"
echo "В отдельном PowerShell перед Maven выполни:"
echo "\$env:UIBASEURL = '$UIBASEURL'"
echo "Ctrl+C завершит пробросы. Кластер останется запущенным."
while true; do check_processes; sleep 2; done
