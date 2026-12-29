# Инструкция по сборке и запуску проекта в Docker

Проект собирается и тестируется в контейнерах Docker (требуется Docker Engine и Docker Compose v2).

## Файлы

- `Dockerfile` — многоэтапная сборка: первый этап использует образ `maven:3.9-eclipse-temurin-17` и выполняет `mvn package` (тесты включены, при `--build-arg SKIP_TESTS=1` тесты пропускаются); второй этап — минимальный образ `eclipse-temurin:17-jre` с полученным jar-файлом.
- `docker-compose.yml` — сервисы:
  - `app` — собирает образ из `Dockerfile` и запускает CLI `java -jar Autosport-0.1.0.jar` (команда по умолчанию `help`);
  - `mongo` — MongoDB 7 для истории объектов (порт 27017);
  - `test` — запускает `mvn -B test` внутри maven-образа (нужно томить текущую директорию).
- `docker-environment.properties` — конфигурация окружения для контейнера (в MongoDB указывает на сервис `mongo` вместо `localhost`).

## Сборка и запуск (сборка выполняет все тесты)

```bash
docker compose build
docker compose up -d
```

После этого сервис `app` запущен, приложение доступно через команды `docker compose run --rm app <command>`.

## Запуск CLI-команд в сервисе `app`

```bash
docker compose run --rm app help
docker compose run --rm app config
docker compose run --rm app demo
docker compose run --rm app history
docker compose run --rm app files
docker compose run --rm app database
```

Для интерактивного меню (нет аргументов или команда `menu`):

```bash
docker compose run --rm app menu
```

## Запуск только тестов

```bash
docker compose run --rm test
```

## Быстрая сборка без тестов

По умолчанию сборка в образе выполняет все тесты. Чтобы собрать образ без тестов:

```bash
docker compose build --build-arg SKIP_TESTS=1
```

Или напрямую:

```bash
docker build --build-arg SKIP_TESTS=1 -t autosport .
```

## Примечания

- H2-база данных хранится в файле `./data/h2db.mv.db` относительно каталога `/app` контейнера.
- Конфигурация монтируется из `docker-environment.properties` в `/app/environment.properties`, поэтому MongoDB доступен через сервис `mongo`.
- Порт MongoDB проброшен наружу (27017), если нужно подключиться с хоста.
