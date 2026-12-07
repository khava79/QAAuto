# базовый докер образ
# каждый раз с нуля строить базовый образ (java, mvn, git)
# голый докер образ и установить java, maven
# ЕСЛИ МОЖНО СОЗДАТЬ ОБРАЗ ПОВЕРХ ДРУГОГО ОБРАЗА, ГДЕ ВСЕ УЖЕ УСТАНОВЛЕНО
# МАРКЕТПЛЕЙС ВСЕХ ДОКЕР ОБРАЗОВ - docker hub
FROM maven:3.9.9-eclipse-temurin-21

# Дефолтные значения аргументов
ARG TEST_PROFILE=api
ARG APIBASEURL=http://localhost:4111
ARG UIBASEURL=http://localhost:3000

# Переменные окружения для контейнера
ENV TEST_PROFILE=${TEST_PROFILE}
ENV APIBASEURL=${APIBASEURL}
ENV UIBASEURL=${UIBASEURL}

# работаем из папки /app
WORKDIR /app

# копируем помник
COPY pom.xml .

# загружаем зависимости и кешируем
RUN mvn dependency:go-offline

# копируем весь проект
COPY . .

# теперь внутри есть зависимости, есть весь проект и мы готовы запускать тесты

USER root

# mvn test -P api
# mvn -DskipTests=true surefire-report:report
# лог выводился не в консоль, а в файл
# bash file
CMD ["/bin/bash", "-o", "pipefail", "-c", "\
    mkdir -p /app/logs && { \
        echo '>>> Running API tests'; \
        mvn -Papi '-Dtest=**/api/**/*Test,!**/TransferWithFraudCheckTest' test; \
        test_status=$?; \
        echo '>>> Generating Surefire report'; \
        mvn surefire-report:report-only; \
        report_status=$?; \
        if [ \"$test_status\" -ne 0 ]; then exit \"$test_status\"; fi; \
        exit \"$report_status\"; \
    } > /app/logs/run.log 2>&1"]