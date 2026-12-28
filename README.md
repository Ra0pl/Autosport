# Autosport — CLI-библиотека управления автоспортивной командой

Учебный проект по дисциплине «Архитектура информационных систем» (ЮФУ, кафедра ИИТ).
Предметная область — **система управления автоспортивной командой**: участники команды, болиды и их
настройки, этапы чемпионата и заявки экипажей, техническое обслуживание, шины, финансы, логистика и
аналитика.

Реализованы **первые три лабораторные работы** методического практикума:

1. **«Проектирование модели предметной области»** — 19 сущностей и 11 перечислений по UML-диаграмме
   классов, бизнес-логика по диаграмме вариантов использования.
2. **«Настройка журнализации событий»** — Maven-проект, log4j2 (консольный и файловый аппендеры с
   ограничением размера файла 500 КБ и 2 резервными копиями), API-класс `AutosportClient`, обобщённые
   методы работы с коллекциями на Stream API и лямбда-выражениях, JUnit 5 тесты.
3. **«Настройка переменных окружения библиотеки»** — хранение параметров в трёх форматах
   (`properties`, `yml`, `xml`), утилиты чтения каждого формата, класс `Constants`, переключение
   файла через JVM-свойство `-Dconfig.path=...`, тесты получения `List<String>` (планеты) и
   `Map<Integer, String>` (месяцы).

Дополнительно реализованы **бизнес-логика** основных вариантов использования и **CLI-запуск**
(`help`, `config`, `demo`). Хранение в CSV/XML, историю изменений в MongoDB и JDBC-провайдеры
планируется добавить в следующих лабораторных работах.

## Требования

- JDK 17 или выше (сборка проверялась на OpenJDK 26)
- Apache Maven 3.9+ (или встроенный Maven IntelliJ IDEA)

## Сборка и запуск

```bash
# запуск всех тестов
mvn clean test

# сборка исполняемого jar (target/Autosport-0.1.0.jar)
mvn clean package

# команды CLI (вывод идёт через логгер, а не System.out)
java -jar target/Autosport-0.1.0.jar help
java -jar target/Autosport-0.1.0.jar config
java -jar target/Autosport-0.1.0.jar demo
```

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
├── Main.java                CLI-точка входа (help / config / demo)
├── config/                  ConfigManager, ConfigFormat, ConfigReader и 3 реализации чтения
├── exception/               AutosportException, ConfigurationException, ValidationException, EntityNotFoundException
├── model/                   сущности и перечисления по UML-диаграмме классов
│   ├── team/                Team, TeamMember (abstract), AdminStaff, MedicalStaff, Coach, Engineer, Mechanic, Driver
│   ├── finance/             FinancialTransaction, TransactionType, FinanceCategory
│   ├── logistics/           Supplier, SupplyOrder, LogisticsTransport и перечисления
│   ├── fleet/               Car, CarSetup, MaintenanceRecord, TireSet, TireUsageRecord и перечисления
│   └── racing/              Race, RaceEntry
├── service/                 AutosportService — бизнес-логика (in-memory)
└── utils/                   CollectionUtils — обобщённые методы над коллекциями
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

## Тестирование

```bash
mvn clean test
```

Тесты JUnit 5:

- `CollectionUtilsTest` — позитивные и негативные сценарии обобщённых методов;
- `LoggingConfigTest` — наличие консольного и файлового аппендеров, уровень `DEBUG`, запись сообщения
  в файл `logs/autosport.log`;
- `ConfigManagerTest` — чтение properties/YAML/XML, `List<String>`, `Map<Integer, String>`, значения по
  умолчанию, `-Dconfig.path`, ошибки отсутствующего файла/формата/типов;
- `AutosportClientTest` — API клиента, конфигурация, обобщённые методы;
- `AutosportServiceTest` — позитивные и негативные сценарии бизнес-логики (участники, болиды и
  версии настроек, заявки и результаты гонок, ТО и финансы, шины/логистика, аналитика);
- `MainTest` — smoke-тесты CLI-команд `help`, `config`, `demo`.

## Git Flow

Проект ведётся по Git Flow:

- `main` — стабильные релизы (начальный коммит; релизы вливаются из `release/*`);
- `develop` — интеграционная ветка;
- `feature/lab1-domain-model`, `feature/lab2-logging`, `feature/lab3-environment-config`,
  `feature/business-logic` — ветки лабораторных работ, влитые в `develop` через `--no-ff`.

## Следующие шаги (следующие лабораторные)

1. История изменения объектов в MongoDB (`HistoryContent`, конвертация JSON Jackson).
2. API для файловых источников данных CSV/XML (`IDataProvider`, `DataProviderCsv`, `DataProviderXml`)
   для каждой сущности.
3. Обработка ошибок и тесты с ожидаемыми исключениями.
4. JDBC-провайдер с переключением платформы СУБД через конфигурацию.
5. Расширение CLI до сигнатуры `<провайдер> <операция> <данные>`.
