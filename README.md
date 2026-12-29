# Autosport — CLI-библиотека управления автоспортивной командой

Учебный проект по дисциплине «Архитектура информационных систем» (ЮФУ, кафедра ИИТ).
Предметная область — **система управления автоспортивной командой**: участники команды, болиды и их
настройки, этапы чемпионата и заявки экипажей, техническое обслуживание, шины, финансы, логистика и
аналитика.

Реализованы **все лабораторные работы** методического практикума:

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
5. **«Реализация API для работы с файловыми источниками данных»** — обобщённый интерфейс
   `IDataProvider<T>`, реализации `DataProviderCsv<T>` (OpenCSV) и `DataProviderXml<T>`
   (Simple XML), отдельный файл на каждую сущность, фабрика `DataProviderFactory`.
6. **«Обработка ошибок»** — `FileUtils` и тесты `FileUtilsTest`: проверка пути к файлу,
   контроль содержимого и количества записей, позитивные и негативные сценарии с ожидаемыми
   исключениями.
7. **«Реализация API для работы с базами данных»** — `JdbcDataProvider<T>` (JDBC CRUD, отдельная
   таблица на сущность), переключение платформы СУБД через `db.platform` (`h2` или `mysql`),
   `DatabaseConfig`, `DatabasePlatform`, тесты `JdbcDataProviderTest`.
8. **«Создание Unit тестов»** — `TestBase` с фабриками тестовых сущностей, наследуемые контрактные
   тесты `AbstractFileDataProviderTest` для CSV и XML, позитивные и негативные тесты каждого
   метода API.

Дополнительно реализованы **бизнес-логика** основных вариантов использования и **CLI-запуск**
(`help`, `config`, `demo`, `history`, `files`, а также CRUD-команды провайдеров `csv`, `xml`, `jdbc`,
`h2`, `mysql`).

## Требования

- JDK 17 или выше (сборка проверялась на OpenJDK 26)
- Apache Maven 3.9+ (или встроенный Maven IntelliJ IDEA)

## Сборка и запуск

Подробная инструкция по запуску и проверке всех компонентов — в файле
[`RUN_AND_VERIFY.md`](RUN_AND_VERIFY.md).

```bash
# запуск всех тестов
mvn clean test

# сборка исполняемого jar (target/Autosport-0.1.0.jar)
mvn clean package

# команды CLI (вывод идёт через логгер, а не System.out)
java -jar target/Autosport-0.1.0.jar help
java -jar target/Autosport-0.1.0.jar config
java -jar target/Autosport-0.1.0.jar demo
java -jar target/Autosport-0.1.0.jar history
java -jar target/Autosport-0.1.0.jar files

# CRUD через файловые и JDBC-провайдеры: <provider> <operation> <entity> [data]
java -jar target/Autosport-0.1.0.jar csv save Team "{\"name\":\"Falcon\",\"baseLocation\":\"Rostov\",\"foundedYear\":2010}"
java -jar target/Autosport-0.1.0.jar csv list Team
java -jar target/Autosport-0.1.0.jar xml save Team "{\"name\":\"Falcon\",\"baseLocation\":\"Rostov\",\"foundedYear\":2010}"
java -jar target/Autosport-0.1.0.jar xml get Team 1
java -jar target/Autosport-0.1.0.jar jdbc save Car "{\"chassisNumber\":\"CAR-1\",\"model\":\"F1\",\"status\":\"READY\"}"
java -jar target/Autosport-0.1.0.jar jdbc list Car
java -jar target/Autosport-0.1.0.jar csv path Team
```

Операции провайдеров: `init`, `save`, `get`, `update`, `delete`, `deleteall`, `list`, `path`.
Провайдеры: `csv`, `xml`, `jdbc` (платформа из `db.platform`), `h2`, `mysql`.
Для получения актуального пути к файлу используйте команду `csv path <Entity>` или `xml path <Entity>`.

### Где сохраняются файлы

Корневой каталог задаётся параметром `data.dir` в `environment.properties` / `.yml` / `.xml`
(по умолчанию `data`, относительно рабочего каталога запуска). Файлы создаются автоматически
при первой операции или по команде `init`; каталоги `data/` добавлены в `.gitignore`.

| Провайдер | Платформа | Расположение |
|---|---|---|
| CSV | H2/MySQL не используется | `<data.dir>/csv/<Entity>.csv` (например, `data/csv/Team.csv`) |
| XML | H2/MySQL не используется | `<data.dir>/xml/<Entity>.xml` (например, `data/xml/Car.xml`) |
| JDBC (`jdbc`) | `db.platform` из конфигурации (по умолчанию `h2`) | таблица `autosport_<entity>` в БД `db.url` (например, `autosport_team`) |
| JDBC (`h2`) | файловая H2 (`jdbc:h2:file:./data/db/autosport`) | `data/db/autosport.mv.db`, таблица `autosport_<entity>` |
| JDBC (`mysql`) | опционально MySQL (`jdbc:mysql://localhost:3306/autosport`) | таблица `autosport_<entity>` в MySQL |

Для каждой доменной сущности создаётся отдельный файл/таблица; в CSV первая строка — заголовок
с именами полей, в XML — корневой элемент `<records>` с элементами `<record>` и `<field name="...">`,
в JDBC таблица содержит колонки `id BIGINT PRIMARY KEY` и `payload CLOB/LONGTEXT` с JSON-состоянием
объекта.

Примеры запуска с явным конфигом и логгером (как в сигнатуре методички):

```bash
java -Dconfig.path=environment.properties -Dlog4j.configurationFile=src/main/resources/log4j2.xml \
  -jar target/Autosport-0.1.0.jar csv save Team "{\"name\":\"Falcon\",\"foundedYear\":2010}"
```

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
├── Main.java                CLI-точка входа (help / config / demo / history / files / провайдеры)
├── config/                  ConfigManager, ConfigFormat, ConfigReader и 3 реализации чтения
├── exception/               AutosportException, ConfigurationException, ValidationException,
│                            EntityNotFoundException, HistoryException, DataProviderException
├── history/                 История объектов в MongoDB: HistoryContent, HistoryStatus, HistoryRepository,
│                            MongoHistoryRepository, HistoryService
├── provider/                IDataProvider, AbstractFileDataProvider, DataProviderCsv, DataProviderXml,
│                            JdbcDataProvider, DataProviderFactory, DataProviderType, DatabaseConfig,
│                            DatabasePlatform, EntityRegistry
├── model/                   сущности и перечисления по UML-диаграмме классов
│   ├── team/                Team, TeamMember (abstract), AdminStaff, MedicalStaff, Coach, Engineer, Mechanic, Driver
│   ├── finance/             FinancialTransaction, TransactionType, FinanceCategory
│   ├── logistics/           Supplier, SupplyOrder, LogisticsTransport и перечисления
│   ├── fleet/               Car, CarSetup, MaintenanceRecord, TireSet, TireUsageRecord и перечисления
│   └── racing/              Race, RaceEntry
├── service/                 AutosportService — бизнес-логика (in-memory) с записью истории в MongoDB
└── utils/                   CollectionUtils — обобщённые методы над коллекциями; JsonUtils — JSON-конвертация;
                             FileUtils — загрузка файлов и контроль содержимого (обработка ошибок)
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

## Лабораторная 5. Файловые источники данных CSV и XML

- `IDataProvider<T>` — общий обобщённый интерфейс CRUD: `initDataSource`, `saveRecord`,
  `updateRecord`, `deleteRecord(T)`, `deleteRecord(long)`, `getRecordById` (возвращает `Optional<T>`),
  `getAllRecords` (неизменяемый список), `deleteAll`, `getDataSourcePath`, `getEntityClass`,
  `getDataSourceDescription`.
- `AbstractFileDataProvider<T>` — общая реализация для файловых форматов: определяет пути
  `<data.dir>/<csv|xml>/<Entity>.<ext>`, разрешает поля сущности через Jackson, генерирует
  идентификаторы, атомарно перезаписывает файл (temp-файл + `ATOMIC_MOVE`), оборачивает ошибки
  в `DataProviderException`, пишет журнал `DEBUG`/`INFO`/`ERROR`.
- `DataProviderCsv<T>` — OpenCSV 5.10: заголовок с именами полей, корректное экранирование запятых,
  кавычек и переводов строк.
- `DataProviderXml<T>` — Simple XML 2.7.1: `<records><record><field name="...">...</field></record></records>`,
  экранирование спецсимволов, пустой корень читается как пустой список.
- `DataProviderType` — перечисление `CSV`/`XML` с именем каталога и расширением.
- `DataProviderFactory` — `create(type, entity, dir)`, `createCsv`, `createXml`, `createJdbc`.
- `EntityRegistry` — реестр 18 конкретных сущностей для CLI и провайдеров.
- `AutosportClient` предоставляет `getDataDirectory()`, `createCsvDataProvider`,
  `createXmlDataProvider`, `createDataProvider`, `createJdbcDataProvider`, `getDatabaseConfig()`.

## Лабораторная 6. Обработка ошибок

- `FileUtils` — методы `uploadFile`, `readLines`, `countRecords`, `getLine`, `exists`:
  проверка имени/пути, отсутствующего файла, каталога вместо файла, чтение строк через Stream API,
  контроль количества непустых записей и диапазона строк. Используются `try-catch-finally`,
  try-with-resources, оборачивание `IOException` в `DataProviderException` и валидация аргументов
  через `ValidationException`.
- `FileUtilsTest` содержит положительные и отрицательные сценарии для каждого метода, включая
  принудительно некорректные имена, отсутствующие файлы, каталог вместо файла, неверный номер
  строки и ошибку чтения через `AutosportClient.uploadFile`.
- Для ошибок файловых провайдеров добавлены отдельные негативные тесты: битый CSV/XML,
  недоступный каталог, неверные аргументы, отсутствующая запись.

## Лабораторная 7. JDBC-провайдер и переключение платформы СУБД

- `JdbcDataProvider<T>` реализует `IDataProvider<T>` поверх JDBC: для каждой сущности своя таблица
  `autosport_<entity>` (`id BIGINT PRIMARY KEY`, `payload CLOB/LONGTEXT` с JSON-состоянием объекта),
  поддержаны `initDataSource`, `saveRecord` (генерация id/замена/вставка), `updateRecord`,
  `deleteRecord(T/long)`, `getRecordById` (`Optional`), `getAllRecords`, `deleteAll`.
- `DatabasePlatform` — `H2` (`h2`, файловая БД по умолчанию, драйвер `org.h2.Driver`, тип `CLOB`)
  и `MYSQL` (`mysql`, драйвер `com.mysql.cj.jdbc.Driver`, тип `LONGTEXT`); алиасы `hsql`/`hsqldb` → H2,
  `mariadb` → MySQL.
- `DatabaseConfig` читает `db.platform`, `db.url`, `db.user`, `db.password` из
  `environment.properties`/`.yml`/`.xml`; `withPlatform` позволяет переключить платформу,
  подставив её URL по умолчанию при смене семейства.
- В `pom.xml` добавлены `com.h2database:h2`, `com.mysql:mysql-connector-j`,
  `com.opencsv:opencsv`, `org.simpleframework:simple-xml`.
- Основная проверенная СУБД — **H2 в файловом режиме**: `db.url=jdbc:h2:file:./data/db/autosport`,
  файл базы `data/db/autosport.mv.db` сохраняется между запусками CLI. В `environment.*` по умолчанию
  прописан именно этот URL. Для быстрых unit-тестов CRUD используется in-memory H2 (`jdbc:h2:mem:...`),
  а отдельный тест `fileBasedH2PersistsRecordsBetweenProviderInstances` проверяет запись в файл и
  чтение новым экземпляром провайдера. MySQL-профиль оставлен опционально и проверяется только на
  уровне конфигурации/URL/драйвера — живой MySQL-сервер для тестов не требуется.
- `JdbcDataProviderTest` проверяет CRUD, генерацию id, даты/перечисления/`null`/наследование,
  отдельные таблицы для всех сущностей, ошибки аргументов и соединения, файловую персистентность,
  конфигурации `environment.*`, переключение платформы через конфиг и фабрику.

## Тестирование

```bash
mvn clean test
```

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
- `MainTest` — smoke-тесты CLI-команд `help`, `config`, `demo`, `history`, неизвестной команды;
- `AbstractFileDataProviderTest` (базовый класс с `TestBase`) и наследники `DataProviderCsvTest`,
  `DataProviderXmlTest` — контрактные позитивные/негативные тесты всех CRUD-методов, форматов
  файлов, экранирования, дат/перечислений, наследования и повреждённых данных;
- `DataProviderFactoryTest` — создание CSV/XML провайдеров, инициализация всех 18 сущностей
  в обоих форматах, ошибки аргументов и неподдерживаемой сущности;
- `JdbcDataProviderTest` — CRUD, таблицы, файловая H2 и персистентность, конфигурация H2/MySQL,
  ошибки соединения;
- `FileUtilsTest` — позитивные и негативные сценарии обработки ошибок файлов;
- `ProviderCliTest` — интеграционные тесты `AutosportClient` и CLI-команд провайдеров
  (`csv`/`xml`/`jdbc`/`h2`/`mysql`, `files`, некорректные команды).

## Git Flow

Проект ведётся по Git Flow:

- `main` — стабильные релизы (начальный коммит; релизы вливаются из `release/*`);
- `develop` — интеграционная ветка;
- `feature/lab1-domain-model`, `feature/lab2-logging`, `feature/lab3-environment-config`,
  `feature/business-logic`, `feature/mongodb-history` — ветки лабораторных работ, влитые в
  `develop` через `--no-ff`;
- `feature/data-providers` — файловые (CSV/XML), JDBC-провайдеры, обработка ошибок и тесты,
  влитая в `develop` через `--no-ff`;
- `feature/h2-persistent-db` — переход H2 на файловый режим хранения и инструкция по запуску/проверке,
  влитая в `develop` через `--no-ff`.
