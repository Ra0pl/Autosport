package ru.sfedu.autosport.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.sfedu.autosport.Constants;
import ru.sfedu.autosport.TestBase;
import ru.sfedu.autosport.config.ConfigManager;
import ru.sfedu.autosport.exception.ConfigurationException;
import ru.sfedu.autosport.exception.DataProviderException;
import ru.sfedu.autosport.exception.EntityNotFoundException;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.model.finance.FinancialTransaction;
import ru.sfedu.autosport.model.fleet.Car;
import ru.sfedu.autosport.model.fleet.CarSetup;
import ru.sfedu.autosport.model.fleet.CarStatus;
import ru.sfedu.autosport.model.team.Driver;
import ru.sfedu.autosport.model.team.Team;

/**
 * Tests for the JDBC data provider and configuration-driven platform switching.
 */
class JdbcDataProviderTest extends TestBase {

    @TempDir
    private Path tempDir;

    private DatabaseConfig h2Config() {
        String url = "jdbc:h2:mem:autosport_" + UUID.randomUUID().toString().replace("-", "")
                + ";DB_CLOSE_DELAY=-1";
        return new DatabaseConfig(DatabasePlatform.H2, url, "sa", "");
    }

    @Test
    void createsExpectedTableAndDescription() {
        JdbcDataProvider<Car> provider = new JdbcDataProvider<>(Car.class, h2Config());

        assertEquals("autosport_car", provider.getTableName());
        assertTrue(provider.getDataSourceDescription().startsWith("h2:jdbc:h2:mem:autosport_"));

        provider.initDataSource();

        assertTrue(provider.getAllRecords().isEmpty());
        assertTrue(provider.getDataSourceDescription().endsWith("/autosport_car"));
    }

    @Test
    void performsCrudOperationsAndGeneratesIds() {
        JdbcDataProvider<Car> provider = new JdbcDataProvider<>(Car.class, h2Config());
        Car first = createCar();
        Car second = createCar();
        second.setChassisNumber("AUT-TEST-002");

        Car savedFirst = provider.saveRecord(first);
        Car savedSecond = provider.saveRecord(second);

        assertEquals(1L, savedFirst.getId());
        assertEquals(2L, savedSecond.getId());
        List<Car> all = provider.getAllRecords();
        assertEquals(2, all.size());
        assertEquals(savedFirst, provider.getRecordById(1L).orElseThrow());
        assertEquals(savedSecond, provider.getRecordById(2L).orElseThrow());
        assertTrue(provider.getRecordById(999L).isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> all.add(createCar()));

        savedFirst.setMileageKm(3000.25);
        savedFirst.setStatus(CarStatus.IN_MAINTENANCE);
        Car updated = provider.updateRecord(savedFirst);
        assertEquals(savedFirst, updated);
        assertEquals(CarStatus.IN_MAINTENANCE, provider.getRecordById(1L).orElseThrow().getStatus());

        assertTrue(provider.deleteRecord(savedSecond));
        assertEquals(1, provider.getAllRecords().size());
        assertFalse(provider.deleteRecord(2L));

        provider.saveRecord(createCar());
        provider.deleteAll();
        assertTrue(provider.getAllRecords().isEmpty());
    }

    @Test
    void saveWithExistingIdReplacesRecord() {
        JdbcDataProvider<Car> provider = new JdbcDataProvider<>(Car.class, h2Config());
        Car saved = provider.saveRecord(createCar());
        Car replacement = createCar();
        replacement.setId(saved.getId());
        replacement.setModel("Replacement model");

        provider.saveRecord(replacement);

        assertEquals(1, provider.getAllRecords().size());
        assertEquals("Replacement model", provider.getRecordById(saved.getId()).orElseThrow().getModel());
    }

    @Test
    void roundTripsDatesEnumsNullsSpecialCharactersAndInheritance() {
        DatabaseConfig config = h2Config();
        JdbcDataProvider<CarSetup> setupProvider = new JdbcDataProvider<>(CarSetup.class, config);
        CarSetup savedSetup = setupProvider.saveRecord(createCarSetup());
        CarSetup restoredSetup = setupProvider.getRecordById(savedSetup.getId()).orElseThrow();
        assertEquals(savedSetup, restoredSetup);
        assertEquals(createCarSetup().getTrackType(), restoredSetup.getTrackType());
        assertEquals(createCarSetup().getCreatedAt(), restoredSetup.getCreatedAt());

        JdbcDataProvider<FinancialTransaction> txProvider =
                new JdbcDataProvider<>(FinancialTransaction.class, config);
        FinancialTransaction savedTx = txProvider.saveRecord(createFinancialTransaction());
        FinancialTransaction restoredTx = txProvider.getRecordById(savedTx.getId()).orElseThrow();
        assertEquals(savedTx, restoredTx);
        assertEquals(null, restoredTx.getSupplyOrderId());

        JdbcDataProvider<Driver> driverProvider = new JdbcDataProvider<>(Driver.class, config);
        Driver savedDriver = driverProvider.saveRecord(createDriver());
        assertEquals(savedDriver, driverProvider.getRecordById(savedDriver.getId()).orElseThrow());
    }

    @Test
    void persistsEachEntityInSeparateTableAndSupportsAllEntities() {
        DatabaseConfig config = h2Config();
        for (Class<?> entityClass : EntityRegistry.allClasses()) {
            JdbcDataProvider<?> provider = new JdbcDataProvider<>(entityClass, config);
            provider.initDataSource();
            assertTrue(provider.getAllRecords().isEmpty(),
                    "Table should be empty for " + entityClass.getSimpleName());
            assertTrue(provider.getTableName().startsWith("autosport_"));
        }

        JdbcDataProvider<Team> teamProvider = new JdbcDataProvider<>(Team.class, config);
        JdbcDataProvider<Car> carProvider = new JdbcDataProvider<>(Car.class, config);
        teamProvider.saveRecord(createTeam());
        carProvider.saveRecord(createCar());
        assertEquals(1, teamProvider.getAllRecords().size());
        assertEquals(1, carProvider.getAllRecords().size());
        assertFalse(teamProvider.getTableName().equals(carProvider.getTableName()));
    }

    @Test
    void rejectsInvalidArgumentsAndMissingRecords() {
        DatabaseConfig config = h2Config();
        JdbcDataProvider<Car> provider = new JdbcDataProvider<>(Car.class, config);
        Car withoutId = createCar();

        assertThrows(ValidationException.class, () -> provider.saveRecord(null));
        assertThrows(ValidationException.class, () -> provider.updateRecord(null));
        assertThrows(ValidationException.class, () -> provider.deleteRecord(null));
        assertThrows(ValidationException.class, () -> provider.deleteRecord(withoutId));
        assertThrows(ValidationException.class, () -> provider.updateRecord(withoutId));
        assertThrows(ValidationException.class, () -> new JdbcDataProvider<>(null, config));
        assertThrows(ValidationException.class, () -> new JdbcDataProvider<>(Car.class, null));
        assertThrows(ValidationException.class,
                () -> new JdbcDataProvider<>(DataProviderFactoryTest.BrokenEntity.class, config));

        Car missing = createCar();
        missing.setId(77L);
        assertThrows(EntityNotFoundException.class, () -> provider.updateRecord(missing));
        assertEquals(Optional.empty(), provider.getRecordById(-1L));
        assertFalse(provider.deleteRecord(-1L));
    }

    @Test
    void wrapsConnectionFailuresIntoDataProviderException() {
        DatabaseConfig broken = new DatabaseConfig(DatabasePlatform.H2,
                "jdbc:h2:tcp://127.0.0.1:1/does-not-exist;IFEXISTS=TRUE", "sa", "");
        JdbcDataProvider<Team> provider = new JdbcDataProvider<>(Team.class, broken);

        assertThrows(DataProviderException.class, provider::initDataSource);
        assertThrows(DataProviderException.class, () -> provider.saveRecord(createTeam()));
    }

    @Test
    void fileBasedH2PersistsRecordsBetweenProviderInstances() throws Exception {
        Path dbDirectory = tempDir.resolve("db");
        Path dbFile = dbDirectory.resolve("autosport");
        String url = "jdbc:h2:file:" + dbFile.toAbsolutePath().toString().replace("\\", "/");
        DatabaseConfig config = new DatabaseConfig(DatabasePlatform.H2, url, "sa", "");

        JdbcDataProvider<Car> firstProvider = new JdbcDataProvider<>(Car.class, config);
        Car saved = firstProvider.saveRecord(createCar());

        assertTrue(saved.getId() != null && saved.getId() == 1L);
        assertTrue(Files.isRegularFile(dbDirectory.resolve("autosport.mv.db")),
                "H2 database file should exist after save");
        assertTrue(Files.size(dbDirectory.resolve("autosport.mv.db")) > 0);

        JdbcDataProvider<Car> reopenedProvider = new JdbcDataProvider<>(Car.class, config);
        assertEquals(saved, reopenedProvider.getRecordById(1L).orElseThrow());
        assertEquals(List.of(saved), reopenedProvider.getAllRecords());
    }

    @Test
    void defaultH2ConfigurationUsesPersistentFileDatabase() throws Exception {
        Path properties = tempDir.resolve("default-h2.properties");
        Files.writeString(properties, "db.platform=h2\n", java.nio.charset.StandardCharsets.UTF_8);

        DatabaseConfig config = DatabaseConfig.fromConfig(ConfigManager.load(properties.toString()));

        assertEquals(DatabasePlatform.H2, config.getPlatform());
        assertEquals(Constants.DEFAULT_H2_URL, config.getUrl());
        assertTrue(config.getUrl().startsWith("jdbc:h2:file:"));
        assertEquals("jdbc:h2:file:./data/db/autosport", config.getUrl());
    }

    @Test
    void bundledEnvironmentConfigsUseFileBasedH2() {
        for (String configPath : List.of("environment.properties", "environment.yml", "environment.xml")) {
            DatabaseConfig config = DatabaseConfig.fromConfig(ConfigManager.load(configPath));
            assertEquals(DatabasePlatform.H2, config.getPlatform(), configPath);
            assertEquals("jdbc:h2:file:./data/db/autosport", config.getUrl(), configPath);
        }
    }

    @Test
    void platformAndDatabaseConfigCanBeSwitchedThroughConfiguration() throws Exception {
        Path properties = tempDir.resolve("environment.properties");
        java.nio.file.Files.writeString(properties,
                "db.platform=mysql\ndb.user=root\ndb.password=secret\n", java.nio.charset.StandardCharsets.UTF_8);
        DatabaseConfig mysql = DatabaseConfig.fromConfig(ConfigManager.load(properties.toString()));

        assertEquals(DatabasePlatform.MYSQL, mysql.getPlatform());
        assertEquals("root", mysql.getUser());
        assertEquals("secret", mysql.getPassword());
        assertEquals(ConstantsDefaults.MYSQL_URL, mysql.getUrl());

        Path h2Properties = tempDir.resolve("h2.properties");
        java.nio.file.Files.writeString(h2Properties,
                "db.platform=hsql\ndb.url=jdbc:h2:mem:custom\n", java.nio.charset.StandardCharsets.UTF_8);
        DatabaseConfig h2 = DatabaseConfig.fromConfig(ConfigManager.load(h2Properties.toString()));
        assertEquals(DatabasePlatform.H2, h2.getPlatform());
        assertEquals("jdbc:h2:mem:custom", h2.getUrl());
        assertEquals(DatabasePlatform.H2, h2.withPlatform(DatabasePlatform.H2).getPlatform());
        assertEquals(DatabasePlatform.MYSQL, h2.withPlatform(DatabasePlatform.MYSQL).getPlatform());
    }

    @Test
    void factoryCreatesJdbcProviderAndRejectsUnknownPlatform() throws Exception {
        Path configPath = tempDir.resolve("db.properties");
        java.nio.file.Files.writeString(configPath,
                "db.platform=h2\ndb.url=jdbc:h2:mem:factory_" + UUID.randomUUID().toString().replace("-", "")
                        + ";DB_CLOSE_DELAY=-1\ndb.user=sa\n",
                java.nio.charset.StandardCharsets.UTF_8);
        ConfigManager configManager = ConfigManager.load(configPath.toString());

        IDataProvider<Team> provider = DataProviderFactory.createJdbc(Team.class, configManager);
        assertInstanceOf(JdbcDataProvider.class, provider);
        provider.initDataSource();
        assertNotNull(provider.getDataSourceDescription());
        assertTrue(provider.getAllRecords().isEmpty());

        Path badConfigPath = tempDir.resolve("bad.properties");
        java.nio.file.Files.writeString(badConfigPath, "db.platform=oracle\n",
                java.nio.charset.StandardCharsets.UTF_8);
        assertThrows(ConfigurationException.class,
                () -> DatabaseConfig.fromConfig(ConfigManager.load(badConfigPath.toString())));
        assertThrows(ConfigurationException.class, () -> DatabasePlatform.fromName("oracle"));
        assertThrows(ConfigurationException.class, () -> DatabasePlatform.fromName(" "));
        assertThrows(ValidationException.class, () -> new DatabaseConfig(null, "url", "user", ""));
        assertThrows(ValidationException.class, () -> new DatabaseConfig(DatabasePlatform.H2, " ", "user", ""));
        assertThrows(ValidationException.class, () -> DatabaseConfig.fromConfig(null));
    }

    private static final class ConstantsDefaults {
        private static final String MYSQL_URL = "jdbc:mysql://localhost:3306/autosport";
    }
}
