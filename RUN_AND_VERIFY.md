# Запуск и проверка Autosport

Инструкция описывает сборку, запуск тестов, проверку CLI, файловых провайдеров CSV/XML и
JDBC-провайдера на **H2 в файловом режиме**.

## 1. Требования

- JDK 17 или выше (проверялось на OpenJDK 27).
- Apache Maven 3.9+.

Проверка версий:

```powershell
java -version
mvn -version
```

Если команда `java` запускает Java 8 (например, `Oracle\Java\javapath`), используйте JDK из
`JAVA_HOME`:

```powershell
& "$env:JAVA_HOME\bin\java.exe" -jar target\Autosport-0.1.0.jar help
```

## 2. Сборка и тесты

Из корня проекта `C:\Users\mmeln\Desktop\r\Autosport`:

```powershell
mvn clean package
```

Команда выполняет все JUnit 5 тесты и собирает исполняемый jar:

```text
target/Autosport-0.1.0.jar
```

Ожидаемый результат в конце вывода Maven:

```text
Tests run: 104, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Запустить только тесты без сборки jar:

```powershell
mvn test
```

Тесты не требуют запущенных MySQL или MongoDB: JDBC-тесты используют встроенную H2
(in-memory для быстрых CRUD-тестов и файловую во временном каталоге для проверки
персистентности), а MongoDB-тесты — встроенный `mongo-java-server`.

## 3. Быстрая проверка CLI

Все команды выполняются из корня проекта. Вывод приложения идёт через log4j2 (консоль + файл
`logs/autosport.log`).

```powershell
java -jar target/Autosport-0.1.0.jar help
java -jar target/Autosport-0.1.0.jar config
java -jar target/Autosport-0.1.0.jar files
java -jar target/Autosport-0.1.0.jar demo
java -jar target/Autosport-0.1.0.jar history
```

В `config` должны отображаться:

```text
db.platform=h2
db.url=jdbc:h2:file:./data/db/autosport
data.dir=data
data.csv.dir=...\data\csv
data.xml.dir=...\data\xml
```

Команда `files` создаёт демонстрационные записи CSV/XML:

- `data/csv/Team.csv`
- `data/csv/Car.csv`
- `data/xml/Team.xml`
- `data/xml/Car.xml`

Команда `demo` выполняет бизнес-сценарий; ошибки подключения к MongoDB не прерывают работу
(история просто отключается с записью в лог). `history` читает записи из MongoDB, если сервер
запущен.

## 4. Проверка JDBC-провайдера на H2

Провайдер `jdbc` использует платформу и URL из `environment.properties` (`db.platform=h2`,
`db.url=jdbc:h2:file:./data/db/autosport`). Команда `h2` дополнительно явно выбирает H2.

### 4.1. Создание таблицы и сохранение записи

```powershell
java -jar target/Autosport-0.1.0.jar h2 init Team
java -jar target/Autosport-0.1.0.jar jdbc save Team "{\"name\":\"Falcon\",\"baseLocation\":\"Rostov\",\"foundedYear\":2010}"
```

В логе должны появиться сообщения `Initialized Team data source` и `SAVED | {...}`.
После сохранения проверьте файл базы:

```powershell
Get-ChildItem data\db
```

Ожидается файл:

```text
data\db\autosport.mv.db
```

### 4.2. Чтение, список, обновление, удаление

```powershell
java -jar target/Autosport-0.1.0.jar jdbc get Team 1
java -jar target/Autosport-0.1.0.jar jdbc list Team
java -jar target/Autosport-0.1.0.jar jdbc update Team "{\"id\":1,\"name\":\"Falcon Updated\",\"baseLocation\":\"Rostov\",\"foundedYear\":2010}"
java -jar target/Autosport-0.1.0.jar jdbc list Team
java -jar target/Autosport-0.1.0.jar jdbc delete Team 1
java -jar target/Autosport-0.1.0.jar jdbc list Team
```

Ожидаемо: после `update` в списке `Falcon Updated`, после `delete` список пуст
(`0 records in ...`).

### 4.3. Проверка сохранения между запусками JVM

1. В одном запуске сохраните запись (если ранее удаляли):

   ```powershell
   java -jar target/Autosport-0.1.0.jar jdbc save Car "{\"chassisNumber\":\"H2-001\",\"model\":\"F1\",\"status\":\"READY\"}"
   ```

2. Полностью закройте процесс (команда завершилась) и в новом запуске прочитайте запись:

   ```powershell
   java -jar target/Autosport-0.1.0.jar jdbc get Car 1
   java -jar target/Autosport-0.1.0.jar jdbc list Car
   ```

Запись должна сохраниться, потому что база файловая (`jdbc:h2:file:./data/db/autosport`), а не
in-memory. Это же проверяется автотестом
`JdbcDataProviderTest.fileBasedH2PersistsRecordsBetweenProviderInstances`.

### 4.4. Проверка других сущностей и CSV/XML

```powershell
java -jar target/Autosport-0.1.0.jar jdbc save Driver "{\"firstName\":\"Alexey\",\"lastName\":\"Smirnov\",\"email\":\"alexey@example.com\",\"active\":true}"
java -jar target/Autosport-0.1.0.jar jdbc list Driver

java -jar target/Autosport-0.1.0.jar csv save Team "{\"name\":\"CSV Team\",\"foundedYear\":2010}"
java -jar target/Autosport-0.1.0.jar csv list Team
java -jar target/Autosport-0.1.0.jar csv path Team

java -jar target/Autosport-0.1.0.jar xml save Team "{\"name\":\"XML Team\",\"foundedYear\":2010}"
java -jar target/Autosport-0.1.0.jar xml list Team
java -jar target/Autosport-0.1.0.jar xml path Team
```

Для каждой сущности создаётся отдельный файл/таблица:

- CSV: `data/csv/<Entity>.csv`;
- XML: `data/xml/<Entity>.xml`;
- JDBC H2: таблица `autosport_<entity>` в `data/db/autosport.mv.db`.

Список доступных сущностей печатается в `help` (Team, Driver, Engineer, Mechanic, Coach,
MedicalStaff, AdminStaff, FinancialTransaction, Supplier, SupplyOrder, LogisticsTransport, Car,
CarSetup, MaintenanceRecord, TireSet, TireUsageRecord, Race, RaceEntry).

## 5. Проверка обработки ошибок

Негативные сценарии можно проверить вручную:

```powershell
java -jar target/Autosport-0.1.0.jar csv get Team 999
java -jar target/Autosport-0.1.0.jar csv save UnknownEntity "{}"
java -jar target/Autosport-0.1.0.jar jdbc get Team not-a-number
java -jar target/Autosport-0.1.0.jar unknown-command
```

Команды не должны аварийно завершать процесс: в лог пишется `ERROR ... Provider command failed`
или `Unknown command`, приложение завершается с кодом 0.

Автотесты обработки ошибок: `FileUtilsTest`, негативные тесты в `AbstractFileDataProviderTest`,
`DataProviderCsvTest`, `DataProviderXmlTest`, `JdbcDataProviderTest`, `ProviderCliTest`.

Для принудительной ошибки отсутствующего файла можно использовать API:

```java
FileUtils.uploadFile("no-such-file.csv"); // DataProviderException
FileUtils.uploadFile("   ");              // ValidationException
```

## 6. Смена конфигурации и логгера

```powershell
java -Dconfig.path=environment.yml -jar target/Autosport-0.1.0.jar config
java -Dconfig.path=environment.xml -jar target/Autosport-0.1.0.jar config
java -Dlog4j.configurationFile=src/main/resources/log4j2.xml -jar target/Autosport-0.1.0.jar demo
```

Чтобы использовать другую файловую БД H2, измените `db.url` в конфигурации, например:

```properties
db.platform=h2
db.url=jdbc:h2:file:./data/db/custom
```

MySQL-профиль (`db.platform=mysql`, `db.url=jdbc:mysql://localhost:3306/autosport`) оставлен
опционально и требует внешнего MySQL-сервера; для сдачи и проверки используется H2.

## 7. Где смотреть результаты и логи

- jar: `target/Autosport-0.1.0.jar`;
- лог: `logs/autosport.log` (консоль + rolling file);
- CSV: `data/csv/`;
- XML: `data/xml/`;
- H2: `data/db/autosport.mv.db`;
- каталог `data/` и `logs/` исключены из Git через `.gitignore`.

## 8. Очистка данных перед повторной проверкой

Чтобы начать с чистой БД и файлов, остановите приложение и удалите каталог `data`:

```powershell
Remove-Item -Recurse -Force data
```

После этого команды `files` или `h2 init <Entity>` создадут файлы и БД заново.
