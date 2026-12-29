# Autosport — CLI-библиотека управления автоспортивной командой

Учебный проект по дисциплине «Архитектура информационных систем» (ЮФУ, кафедра ИИТ).
Предметная область — **система управления автоспортивной командой**: участники команды, болиды и их
настройки, этапы чемпионата и заявки экипажей, техническое обслуживание, шины, финансы, логистика и
аналитика.

Реализованы **лабораторные работы** методического практикума:

1. **«Проектирование модели предметной области»** — 19 сущностей и 11 перечислений по UML-диаграмме
   классов, бизнес-логика по диаграмме вариантов использования.
2. **«Настройка журнализации событий»** — Maven-проект, log4j2 (консольный и файловый аппендеры с
   ограничением размера файла 500 КБ и 2 резервными копиями), API-класс `AutosportClient`, обобщённые
   методы работы с коллекциями на Stream API и лямбда-выражениях, JUnit 5 тесты.
3. **«Настройка переменных окружения библиотеки»** — хранение параметров в трёх форматах
   (`properties`, `yml`, `xml`), утилиты чтения каждого формата, класс `Constants`, переключение
   файла через JVM-свойство `-Dconfig.path=...`, тесты получения `List<String>` (планеты) и
   `Map<Integer, String>` (месяцы).
4. **«История изменения объектов в MongoDB»** — entity-bean `HistoryContent`, официальный
   MongoDB Java Driver (`mongodb-driver-sync`), репозиторий с CRUD и запросами по предметной
   области, конвертация объектов в JSON и обратно средствами Jackson, запись истории операций
   бизнес-логики со статусами `SUCCESS`/`FAULT`.
5. **Файловые провайдеры CSV/XML** — чтение и запись сущностей через `IDataProvider`,
   `DataProviderCsv`, `DataProviderXml` и `DataProviderFactory`.
6. **Реляционная база данных H2** — 13 таблиц со связями и каскадами, JDBC-провайдеры для всех
   сущностей, персистентное хранение в `./data/h2db`.

Дополнительно реализованы **полная бизнес-логика (CRUD)** для всех сущностей, **интерактивное
консольное меню** с доступом ко всем операциям и **CLI-запуск** (`help`, `config`, `demo`, `history`,
`files`, `database`, `menu`).

## Требования

- JDK 17 или выше (сборка проверялась на OpenJDK 26)
- Apache Maven 3.9+ (или встроенный Maven IntelliJ IDEA)

## Сборка и запуск

```bash
# запуск всех тестов
mvn clean test

# запуск только CRUD-тестов (JUnit 5 tag "crud")
mvn clean test -Pcrud

# сборка исполняемого jar (target/Autosport-0.1.0.jar)
mvn clean package

# команды CLI (вывод идёт через логгер, а не System.out)
java -jar target/Autosport-0.1.0.jar help
java -jar target/Autosport-0.1.0.jar config
java -jar target/Autosport-0.1.0.jar demo
java -jar target/Autosport-0.1.0.jar history
java -jar target/Autosport-0.1.0.jar files
java -jar target/Autosport-0.1.0.jar database

# интерактивное меню (также запускается без аргументов)
java -jar target/Autosport-0.1.0.jar menu
```

Интерактивное меню (`ru.sfedu.autosport.ConsoleMenu`) запускается командой `menu` (или без
аргументов) и открывает иерархическое меню.

- Главное меню содержит разделы 1-13 по сущностям (Teams, Team members, Cars, Car setups,
  Maintenance, Races, Race entries and results, Finance, Suppliers, Supply orders,
  Logistics transports, Tire sets, Tire usages), а также Analytics and reports (14),
  просмотр таблиц H2 (15), историю MongoDB (16), демо CSV/XML (17), полный demo-сценарий
  (18), показ конфигурации (19) и справку (20); выход — `0 - Exit`.
- Подменю каждой сущности содержит список, поиск по id, создание, обновление и удаление
  (CRUD). Дополнительные операции: расчёт баланса команды и отчёты аналитики (Teams),
  регистрация, удаление и назначение специализации инженера (Team members),
  декомпозиция машин (Cars), планирование и выполнение ТО (Maintenance), запись гонок
  и результатов (Race entries), назначение шин и их использование (Tire sets,
  Tire usages), список транзакций и расчёт баланса (Finance).
Подписи меню написаны на ASCII, чтобы корректно отображаться в консоли Windows. При удалении
сущностей выполняются каскадные операции и пересчёт связанных показателей (баланс команды,
статистика пилотов, износ шин).

Для записи истории в `demo` и чтения в `history` нужен запущенный MongoDB (по умолчанию
`mongodb://localhost:27017`, база `autosport`, коллекция `history`). Без доступного сервера
команда `demo` всё равно выполняет бизнес-сценарий: ошибка записи истории журналируется, а
запись истории отключается до конца работы клиента. Юнит-тесты MongoDB используют встроенный
wire-protocol сервер `mongo-java-server` и **не требуют** установленного MongoDB.

Выбор файла окружения и конфигурации логгера:

```bash
java -Dconfig.path=environment.yml -jar target/Autosport-0.1.0.jar config
java -Dlog4j.configurationFile=path/to/log4j2.xml -jar target/Autosport-0.1.0.jar demo
```

В PowerShell JVM-свойства с путями при необходимости заключаются в кавычки:
`java "-Dconfig.path=environment.yml" -jar target/Autosport-0.1.0.jar config`.

> **Если команда `java` запускает Java 8** (например, из `Oracle\Java\javapath`), появится ошибка
> `UnsupportedClassVersionError ... class file version 61.0`: jar собран под Java 17+. Запускайте
> приложение через JDK из `JAVA_HOME`:
>
> ```powershell
> & "$env:JAVA_HOME\bin\java.exe" -jar target/Autosport-0.1.0.jar help
> ```
>
> В `cmd.exe`: `"%JAVA_HOME%\bin\java.exe" -jar target\Autosport-0.1.0.jar help`.
> В PowerShell команду `java` можно перенаправить на JDK 26 функцией-обёрткой в профиле
> `Documents\WindowsPowerShell\Microsoft.PowerShell_profile.ps1`.

## Структура проекта

```text
environment.properties       переменные окружения (основной формат по умолчанию)
environment.yml              те же параметры в YAML
environment.xml              те же параметры в XML
src/main/java/ru/sfedu/autosport
├── Constants.java           константы JVM-свойств, ключей и значений по умолчанию
├── AutosportClient.java     публичный API библиотеки (конфигурация, логирование, коллекции, сервис)
├── ConsoleMenu.java         интерактивное ASCII-меню: полный CRUD всех сущностей и бизнес-операции
├── Main.java                CLI-точка входа (help / config / demo / history / files / database / menu)
├── config/                  ConfigManager, ConfigFormat, ConfigReader и 3 реализации чтения
├── exception/               AutosportException, ConfigurationException, ValidationException, EntityNotFoundException, HistoryException
├── history/                 История объектов в MongoDB: HistoryContent, HistoryStatus, HistoryRepository,
│                            MongoHistoryRepository, HistoryService
├── model/                   сущности и перечисления по UML-диаграмме классов
│   ├── team/                Team, TeamMember (abstract), AdminStaff, MedicalStaff, Coach, Engineer, Mechanic, Driver
│   ├── finance/             FinancialTransaction, TransactionType, FinanceCategory
│   ├── logistics/           Supplier, SupplyOrder, LogisticsTransport и перечисления
│   ├── fleet/               Car, CarSetup, MaintenanceRecord, TireSet, TireUsageRecord и перечисления
│   └── racing/              Race, RaceEntry
├── provider/                IDataProvider, CSV/XML-провайдеры, DataProviderFactory
│   └── jdbc/                H2Database, AutosportDatabase и JDBC-провайдеры 13 таблиц
├── service/                 AutosportService — бизнес-логика, CRUD, каскады, аналитика, запись истории
└── utils/                   CollectionUtils — обобщённые методы над коллекциями; JsonUtils — JSON-конвертация
src/main/resources/log4j2.xml конфигурация логгера (STDOUT + RollingFile)
src/test/java/...             JUnit 5 тесты
src/test/resources/config/    тестовые конфигурации со списком планет и картой месяцев
```

## Лабораторная 1. Модель предметной области и бизнес-логика

Сущности сгенерированы по диаграмме классов: поля, геттеры/сеттеры, конструкторы без параметров и со
всеми параметрами, `equals`/`hashCode`/`toString`. Реализованы обобщение (`TeamMember` → 6 подклассов),
агрегация/композиция (связи через идентификаторы `teamId`, `carId`, `raceId`, `supplyOrderId` и т.д.),
вычисляемое свойство `SupplyOrder.getTotalAmount() = quantity * unitPrice`.

Основные методы `AutosportService` (пакет `service`):

| Вариант использования | Метод |
|---|---|
| Зарегистрировать участника команды | `registerTeamMember(teamId, member)` |
| Обновить данные участника | `updateTeamMember(memberId, updatedData)` |
| Исключить участника из команды | `removeTeamMember(memberId)` |
| Назначить специализацию инженеру | `assignEngineerSpecialization(...)` |
| Добавить болид в парк команды | `addCar(teamId, car)` |
| Изменить конфигурацию болида и сохранить версию настроек | `changeCarConfiguration(carId, engineerId, setup)` |
| Списать болид | `decommissionCar(carId)` |
| Создать этап чемпионата | `createRace(race)` |
| Заявить экипаж на гонку (проверка готовности болида и допуска пилота) | `enterRace(raceId, driverId, carId)` |
| Запланировать техническое обслуживание | `planMaintenance(...)` |
| Провести ТО, зафиксировать результаты и затраты | `performMaintenance(...)` |
| Просмотреть историю ТО (с фильтром по болиду) | `viewMaintenanceHistory(carId)` |
| Зафиксировать результат гонки и рассчитать очки пилота | `recordRaceResult(...)`, `calculatePoints(position)` |
| Сформировать аналитический отчёт | `buildAnalyticsReport(teamId)`, `buildDriverPerformanceReport(driverId)`, `calculateTotalCarCosts(carId)` |
| Финансовые операции | `addFinancialTransaction(teamId, transaction)` |
| Логистика, поставки, шины | `addSupplier`, `createSupplyOrder`, `addLogisticsTransport`, `addTireSet`, `recordTireUsage` |

Бизнес-правила: проверка обязательных полей и дат, уникальность email, VIN/номера шасси, кодов
комплектов шин, номера заказа; запрет настройки/ТО списанного болида; допуск пилота к гонке только при
действующей лицензии, медицинском допуске и активности; готовность болида — статус `READY`; механик и
инженер должны быть из команды болида; уникальность результатов по позициям и заявок экипажа; расчёт
очков по таблице 25-18-15-12-10-8-6-4-2-1; списание шин при износе 100%; расходы на ремонт уменьшают
баланс команды.

## Лабораторная 2. Журналирование и обобщённые методы

- `src/main/resources/log4j2.xml`: аппендеры `STDOUT` (Console) и `FILE` (RollingFile,
  `logs/autosport.log`, размер 500 КБ, 2 резервные копии, `immediateFlush=true`), уровень `DEBUG` для
  пакета `ru.sfedu.autosport`, шаблоны сообщений как в методичке.
- `AutosportClient` пишет в лог информацию о запуске и параметрах JVM (`logBasicSystemInfo()`),
  предоставляет обёртки над обобщёнными методами и доступ к `ConfigManager` и `AutosportService`.
- `CollectionUtils`: `filter`, `map`, `sort` (natural/comparator), `groupBy`, `sum`, `findFirst`,
  `toMap`, `requireNotNull`. Все методы используют Stream API и лямбда-выражения, пишут `DEBUG`/`ERROR`
  в лог и выбрасывают `IllegalArgumentException` при некорректных аргументах.
- В основном коде проекта нет `System.out.println()` — вывод CLI и отладочная информация идут через
  log4j2. В тестах системный вывод допустим.

## Лабораторная 3. Переменные окружения

- `ConfigReader` — интерфейс чтения; реализации:
  - `PropertiesConfigReader` — `.properties` (UTF-8),
  - `YamlConfigReader` — `.yml`/`.yaml` через Jackson YAML (вложенные словари разворачиваются в
    ключи через точку, списки склеиваются через запятую),
  - `XmlConfigReader` — `.xml` (`<configuration><property name="key">value</property>...`),
    парсер DOM с отключением DOCTYPE/внешних сущностей.
- `ConfigManager` — загрузка файла с файловой системы или из classpath, выбор формата по расширению,
  типизированные геттеры (`getString`, `getInt`, `getLong`, `getDouble`, `getBoolean`,
  `getRequiredString`), `getList(key)` для `List<String>`, `getIntKeyMap(prefix)` для
  `Map<Integer, String>`.
- Путь к конфигурации задаётся JVM-свойством `-Dconfig.path=...` (поддерживается также алиас
  `-Dconfig=...`), по умолчанию используется `environment.properties`.
- Тестовые конфигурации (`src/test/resources/config/environment.{properties,yml,xml}`) содержат
  `planets=Земля,Сатурн,Марс,Венера` / YAML-список / XML-свойства и `months.1..12`; тесты
  `ConfigManagerTest` и `AutosportClientTest` проверяют получение списка планет и карты месяцев для
  всех трёх форматов.

## Лабораторная 4. История изменения объектов в MongoDB

- `HistoryContent` — entity-bean, сохраняемый в MongoDB: `id` (UUID-строка), `className`
  (`getSimpleName()`), `createdDate`, `actor` (по умолчанию `system` из `Constants.DEFAULT_ACTOR`),
  `methodName`, `object` (`Map<String, Object>` — JSON-представление состояния объекта после
  операции), `status` (`HistoryStatus.SUCCESS` или `FAULT`).
- `JsonUtils` — конвертация объектов в JSON-совместимую карту (`objectToMap`), в JSON-строку
  (`objectToJson`), обратно в объект (`mapToObject`, `jsonToObject`) и списка карт в список
  объектов (`jsonArrayToObjectList`). Поддерживаются `java.time` (`LocalDate`, `LocalDateTime`)
  и перечисления; ошибки конвертации оборачиваются в `ValidationException`.
- `HistoryRepository` — интерфейс репозитория: `save`, `findById`, `findAll`, `findLatest`,
  `findByClassName`, `findByObjectId`, `findByClassNameAndObjectId`, `findByMethodName`,
  `findByStatus`, `findByActor`, `findByDateRange`, `count`, `deleteById`, `deleteAll`.
- `MongoHistoryRepository` — реализация на официальном драйвере `mongodb-driver-sync`
  (MongoDB 5+). Подключение настраивается в `environment.properties` / `.yml` / `.xml`:
  `mongo.uri` (`mongodb://localhost:27017`), `mongo.database` (`autosport`), `mongo.collection`
  (`history`). Документ содержит поля `_id`, `className`, `createdDate`, `actor`, `methodName`,
  `object`, `status`. Клиент создаётся лениво при первой операции, поддерживается `close()`.
- `HistoryService` — формирует `HistoryContent` и сохраняет через `HistoryRepository`.
- `AutosportService` принимает `HistoryRepository` (конструктор `AutosportService(historyRepository)`;
  без аргументов история отключена). Изменяющие методы бизнес-логики записывают `SUCCESS` с
  состоянием объекта после операции, а при исключении — `FAULT` с переданным/текущим состоянием.
  Ошибка хранилища журналируется и отключает запись истории, не прерывая бизнес-операцию.
- `AutosportClient` создаёт `MongoHistoryRepository` из конфигурации, передаёт его в
  `AutosportService` и закрывает при `close()`; `AutosportClient.getHistoryRepository()` возвращает
  репозиторий для запросов (команда CLI `history` показывает последние 20 записей).
- Тесты `MongoHistoryRepositoryTest`, `HistoryServiceTest`, `AutosportServiceHistoryTest`,
  `AutosportClientHistoryTest`, `JsonUtilsTest` проверяют сохранение entity-bean, запросы,
  конвертацию JSON, запись `SUCCESS`/`FAULT`, работу с конфигурацией и устойчивость к недоступной
  БД. Используется встроенный сервер `de.bwaldvogel:mongo-java-server` (test scope), поэтому
  внешний MongoDB для `mvn test` не требуется.

## Обработка исключений

В приложении используются собственные исключения `AutosportException` и её наследники
`ValidationException`, `EntityNotFoundException`, `DatabaseIntegrityException`, `DataProviderException`,
`ConfigurationException`, `HistoryException`. Исключительные ситуации обрабатываются через `try/catch`:

- `AutosportService` оборачивает каждую мутирующую операцию, пишет ошибку в лог со stacktrace,
  фиксирует `FAULT` в истории объектов и пробрасывает доменное исключение (или оборачивает
  непредвиденную ошибку в `AutosportException`); ошибки персистентности H2 логируются в `persist`;
- `AbstractJdbcDataProvider` перехватывает `SQLException` и преобразует их в
  `DatabaseIntegrityException`/`EntityNotFoundException`, а `AbstractFileDataProvider` —
  ошибки ввода-вывода и формата в `DataProviderException`;
- `ConsoleMenu` перехватывает ошибки действий и некорректный ввод (числа, даты, перечисления),
  не завершая интерактивную сессию; `Main` перехватывает ошибки CLI-команд и логирует их;
- запись истории в MongoDB устойчива к недоступности хранилища: ошибка логируется, история
  отключается, а бизнес-операция продолжает выполняться.

## Тестирование

```bash
# все тесты проекта
mvn clean test

# только CRUD-тесты (профиль crud, JUnit 5 @Tag("crud"))
mvn clean test -Pcrud
```

CRUD-тесты помечены тегом `crud` и могут запускаться отдельно профилем Maven `crud`
(Surefire `<groups>crud</groups>`): `ServiceCrudTest`, `ServiceCrudExceptionTest`,
`ConsoleMenuTest`, `H2DatabaseTest`, `DataProviderCsvTest`, `DataProviderXmlTest`.
Обычный `mvn clean test` при этом запускает все тесты, включая CRUD.

Тесты JUnit 5:

- `CollectionUtilsTest` — позитивные и негативные сценарии обобщённых методов;
- `JsonUtilsTest` — конвертация объектов/списков в JSON-карты и обратно, `java.time`, ошибки;
- `MongoHistoryRepositoryTest` — сохранение `HistoryContent`, CRUD, запросы по классу, объекту,
  методу, статусу, автору, диапазону дат, закрытый репозиторий, конфигурация;
- `HistoryServiceTest` — формирование записей истории, актор по умолчанию, валидация;
- `AutosportServiceHistoryTest` — запись `SUCCESS`/`FAULT` бизнес-операциями, деградация без MongoDB;
- `AutosportClientHistoryTest` — связывание клиента, конфигурации и MongoDB-репозитория;
- `LoggingConfigTest` — наличие консольного и файлового аппендеров, уровень `DEBUG`, запись сообщения
  в файл `logs/autosport.log`;
- `ConfigManagerTest` — чтение properties/YAML/XML, `List<String>`, `Map<Integer, String>`, значения по
  умолчанию, `-Dconfig.path`, ошибки отсутствующего файла/формата/типов;
- `AutosportClientTest` — API клиента, конфигурация, обобщённые методы;
- `AutosportServiceTest` — позитивные и негативные сценарии бизнес-логики (участники, болиды и
  версии настроек, заявки и результаты гонок, ТО и финансы, шины/логистика, аналитика);
- `MainTest` — smoke-тесты CLI-команд `help`, `config`, `demo`, `history`, неизвестной команды и
  интерактивного меню;
- `ConsoleMenuTest` — сценарии интерактивного меню (CRUD команды, чтение, обновление, удаление,
  обработка некорректного ввода, отсутствующих записей и ошибок действий);
- `ServiceCrudTest` — create/update/delete всех сущностей (включая подтипы `TeamMember`), каскады,
  пересчёт баланса/статистики/износа шин и проверка персистентности в H2 после перезапуска;
- `ServiceCrudExceptionTest` — негативные CRUD-сценарии всех 13 сущностей: `ValidationException`,
  `EntityNotFoundException`, дубликаты, неверные ссылки и состояния, ошибки персистентности;
- `H2DatabaseTest`, `DataProviderCsvTest`, `DataProviderXmlTest`, `DataProviderFactoryTest` —
  реляционное и файловое хранение (CRUD, уникальные индексы, внешние ключи, повреждённые файлы).

## Запуск в Docker

Проект можно собрать и запустить в контейнерах Docker (требуется Docker Engine и Docker Compose v2).
Инструкция — в файле `DOCKER_SETUP.md`.

```bash
# сборка (выполняет все тесты) и запуск
docker compose build
docker compose up -d

# CLI-команды
docker compose run --rm app help
docker compose run --rm app config
docker compose run --rm app demo
docker compose run --rm app menu

# только тесты
docker compose run --rm test
```

## Git Flow

Проект ведётся по Git Flow:

- `main` — стабильные релизы (начальный коммит; релизы вливаются из `release/*`);
- `develop` — интеграционная ветка;
- `feature/lab1-domain-model`, `feature/lab2-logging`, `feature/lab3-environment-config`,
  `feature/business-logic`, `feature/mongodb-history`, `feature/file-data-providers`,
  `feature/h2-database`, `feature/interactive-menu`, `feature/full-crud-menu`,
  `feature/error-handling-crud-tests` — ветки, влитые в `develop` через `--no-ff`.
