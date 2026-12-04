# Отчёт по Заданию 4: CI/CD и развёртывание в Kubernetes с помощью Helm

## 1. Описание внесённых изменений

### 1.1. Реализация `booking-service` (Java 17 + Spring Boot)
* Приложение реализовано на стеке **Java 17 / Spring Boot 3.2.5 / Gradle** в соответствии со стеком проекта.
* Реализованы обязательные HTTP-эндпоинты:
    * `GET /ping` — проверка доступности сервиса (возвращает `pong` или `pong (Feature X enabled)` при активном фича-флаге);
    * `GET /health` — проверка состояния приложения (`{"status": "UP"}`);
    * `GET /ready` — проверка готовности принимать трафик (`{"status": "READY"}`);
    * `GET /feature` — функциональный маршрут, управляемый переменной окружения `ENABLE_FEATURE_X` (возвращает `200 OK` при `ENABLE_FEATURE_X=true` и `404 Not Found` при `false`).
* Добавлены модульные (unit) тесты (`BookingApplicationTests.java`) для проверки поведения приложения с включённым и выключенным фича-флагом.
* Подготовлен многоступенчатый `Dockerfile` (сборка JAR-файла на базе `gradle:8.7-jdk17` и запуск на лёгком `eclipse-temurin:17-jre-alpine` с установленным `curl`).

### 1.2. Доработка Helm-чарта (`helm/booking-service/`)
* В шаблон `templates/deployment.yaml` добавлены:
    * динамическая подстановка политики загрузки образа `imagePullPolicy: {{ .Values.image.pullPolicy }}`;
    * передача переменных окружения (`ENABLE_FEATURE_X` и список `env`);
    * настройка `livenessProbe` и `readinessProbe` (HTTP-проверки на `/ping`, порт `8080`);
    * ограничение вычислительных ресурсов (`resources.requests` и `resources.limits` для CPU и памяти).
* Подготовлены конфигурационные файлы для двух окружений:
    * **`values-staging.yaml`**: `replicaCount: 1`, `ENABLE_FEATURE_X: "true"`, профиль `staging`, умеренные лимиты ресурсов (`200m–400m` CPU, `256Mi–512Mi` RAM).
    * **`values-prod.yaml`**: `replicaCount: 3` (отказоустойчивость), `ENABLE_FEATURE_X: "false"`, профиль `prod`, повышенные лимиты ресурсов (`500m–1000m` CPU, `512Mi–1Gi` RAM).

### 1.3. Настройка CI/CD пайплайна (`.gitlab-ci.yml`)
Реализован 5-этапный пайплайн:
1. **`unit-test`** — запуск модульных тестов (`gradle test`) в контейнере Gradle.
2. **`build`** — сборка Docker-образа `booking-service:latest`.
3. **`test`** — запуск контейнера во временном окружении с `ENABLE_FEATURE_X=true` и smoke-тестирование эндпоинтов `/ping`, `/health`, `/ready`, `/feature` через `curl`.
4. **`deploy`** — развёртывание приложения в кластер Kubernetes (`docker-desktop`) с помощью `helm upgrade --install` и конфигурации `values-staging.yaml`.
5. **`tag`** — автоматическая маркировка релиза Git-тегом с временной меткой (`release-YYYYMMDD-HHMMSS`).

---

## 2. Особенности окружения запуска
* Развёртывание и тестирование проводилось на **Windows 10** с использованием локального кластера **Kubernetes в составе Docker Desktop** (`context: docker-desktop`).
* Поскольку Docker Desktop использует единый демон Docker для локальных образов и кластера Kubernetes, локально собранный образ `booking-service:latest` с политикой `imagePullPolicy: IfNotPresent` доступен подам напрямую без необходимости отдельного шага загрузки образа (`minikube image load`).
* Внутрикластерная доступность DNS (`http://booking-service/ping`) и внешний доступ через `kubectl port-forward svc/booking-service 8080:80` успешно подтверждены.

---

## 3. Содержимое директории `task4/results/`
* `README.md` — данное описание выполненных изменений и архитектуры решения.
* `.gitlab-ci.yml` — конфигурация CI/CD пайплайна.
* `values-staging.yaml` — конфигурация Helm для staging-окружения (1 реплика, `ENABLE_FEATURE_X="true"`).
* `values-prod.yaml` — конфигурация Helm для production-окружения (3 реплики, `ENABLE_FEATURE_X="false"`).
* `k8s-pods-services.txt` — вывод состояния подов и сервисов в кластере (`kubectl get pods`, `kubectl get services`).
* `docker-images-and-nodes.txt` — список собранных Docker-образов и статус ноды Kubernetes (`docker-desktop`).
* `ci-pipeline.log` - лог успешного прохождения стадий пайплайна CI/CD.
* Скриншоты:
    * успешный ответ `/ping` (`pong (Feature X enabled)`) через `port-forward`;
    * результат выполнения `./check-dns.sh` (успешное разрешение имени `booking-service` внутри кластера);
    * результат выполнения `./check-status.sh` (статус деплоймента, сервиса и Helm-релиза);