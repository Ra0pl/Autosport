package ru.sfedu.autosport.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.sfedu.autosport.TestBase;
import ru.sfedu.autosport.exception.DataProviderException;
import ru.sfedu.autosport.exception.EntityNotFoundException;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.model.finance.FinancialTransaction;
import ru.sfedu.autosport.model.fleet.Car;
import ru.sfedu.autosport.model.fleet.CarSetup;
import ru.sfedu.autosport.model.team.Driver;
import ru.sfedu.autosport.model.team.Team;

/**
 * Shared contract tests for all file data provider implementations.
 * Concrete subclasses provide the CSV or XML provider under test.
 */
@Tag("crud")
abstract class AbstractFileDataProviderTest extends TestBase {

    @TempDir
    protected Path tempDir;

    protected abstract <T> IDataProvider<T> createProvider(Class<T> entityClass, Path dataDirectory);

    protected abstract DataProviderType expectedType();

    @Test
    void initDataSourceCreatesFileInExpectedDirectory() {
        IDataProvider<Car> provider = createProvider(Car.class, tempDir);
        Path expected = tempDir.toAbsolutePath().normalize()
                .resolve(expectedType().getFolderName())
                .resolve("Car." + expectedType().getExtension());

        assertEquals(expected, provider.getDataSourcePath());
        assertEquals(tempDir.toAbsolutePath().normalize(), provider.getDataDirectory());
        assertEquals(expectedType(), provider.getProviderType());
        assertEquals(Car.class, provider.getEntityClass());
        assertTrue(provider.getFieldNames().containsAll(
                List.of("id", "chassisNumber", "model", "role", "status", "teamId")));
        assertFalse(Files.exists(expected));

        provider.initDataSource();

        assertTrue(Files.isRegularFile(expected));
        assertTrue(provider.getAllRecords().isEmpty());
    }

    @Test
    void saveGeneratesIdsAndReadsRecordsBack() {
        IDataProvider<Car> provider = createProvider(Car.class, tempDir);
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
    }

    @Test
    void initDataSourceDoesNotTruncateExistingRecords() {
        IDataProvider<Car> provider = createProvider(Car.class, tempDir);
        provider.saveRecord(createCar());

        provider.initDataSource();

        assertEquals(1, provider.getAllRecords().size());
    }

    @Test
    void saveWithExistingIdReplacesRecord() {
        IDataProvider<Car> provider = createProvider(Car.class, tempDir);
        Car saved = provider.saveRecord(createCar());
        Car replacement = createCar();
        replacement.setId(saved.getId());
        replacement.setModel("Updated model");

        provider.saveRecord(replacement);

        assertEquals(1, provider.getAllRecords().size());
        assertEquals("Updated model", provider.getRecordById(saved.getId()).orElseThrow().getModel());
    }

    @Test
    void updateChangesExistingRecordAndRejectsMissingRecord() {
        IDataProvider<Car> provider = createProvider(Car.class, tempDir);
        Car saved = provider.saveRecord(createCar());
        saved.setMileageKm(2500.75);
        saved.setStatus(ru.sfedu.autosport.model.fleet.CarStatus.IN_MAINTENANCE);

        Car updated = provider.updateRecord(saved);

        assertEquals(saved, updated);
        assertEquals(2500.75, provider.getRecordById(saved.getId()).orElseThrow().getMileageKm());
        assertEquals(ru.sfedu.autosport.model.fleet.CarStatus.IN_MAINTENANCE,
                provider.getRecordById(saved.getId()).orElseThrow().getStatus());

        Car missing = createCar();
        missing.setId(100L);
        assertThrows(EntityNotFoundException.class, () -> provider.updateRecord(missing));
    }

    @Test
    void deleteRemovesRecordByEntityIdAndDeletesAll() {
        IDataProvider<Car> provider = createProvider(Car.class, tempDir);
        Car first = provider.saveRecord(createCar());
        Car second = createCar();
        second.setChassisNumber("AUT-TEST-002");
        provider.saveRecord(second);

        assertTrue(provider.deleteRecord(first));
        assertEquals(1, provider.getAllRecords().size());
        assertFalse(provider.deleteRecord(1L));

        second.setId(2L);
        assertTrue(provider.deleteRecord(2L));
        assertTrue(provider.getAllRecords().isEmpty());

        provider.saveRecord(createCar());
        provider.deleteAll();
        assertTrue(provider.getAllRecords().isEmpty());
    }

    @Test
    void roundTripsDatesEnumsNullsAndSpecialCharacters() {
        IDataProvider<CarSetup> setupProvider = createProvider(CarSetup.class, tempDir);
        CarSetup setup = createCarSetup();
        CarSetup savedSetup = setupProvider.saveRecord(setup);

        CarSetup restoredSetup = setupProvider.getRecordById(savedSetup.getId()).orElseThrow();
        assertEquals(savedSetup, restoredSetup);
        assertEquals(LocalDateTime.of(2026, 12, 29, 12, 34, 56, 123_000_000), restoredSetup.getCreatedAt());
        assertEquals(setup.getTrackType(), restoredSetup.getTrackType());

        IDataProvider<FinancialTransaction> transactionProvider =
                createProvider(FinancialTransaction.class, tempDir);
        FinancialTransaction savedTransaction = transactionProvider.saveRecord(createFinancialTransaction());
        FinancialTransaction restoredTransaction =
                transactionProvider.getRecordById(savedTransaction.getId()).orElseThrow();
        assertEquals(savedTransaction, restoredTransaction);
        assertEquals(null, restoredTransaction.getSupplyOrderId());
        assertEquals(createFinancialTransaction().getDescription(), restoredTransaction.getDescription());
    }

    @Test
    void roundTripsInheritedTeamMemberFields() {
        IDataProvider<Driver> provider = createProvider(Driver.class, tempDir);
        Driver saved = provider.saveRecord(createDriver());

        assertEquals(saved, provider.getRecordById(saved.getId()).orElseThrow());
    }

    @Test
    void persistsEachEntityTypeInSeparateFile() {
        IDataProvider<Team> teamProvider = createProvider(Team.class, tempDir);
        IDataProvider<Car> carProvider = createProvider(Car.class, tempDir);

        teamProvider.saveRecord(createTeam());
        carProvider.saveRecord(createCar());

        assertTrue(Files.exists(teamProvider.getDataSourcePath()));
        assertTrue(Files.exists(carProvider.getDataSourcePath()));
        assertFalse(teamProvider.getDataSourcePath().equals(carProvider.getDataSourcePath()));
        assertEquals(1, teamProvider.getAllRecords().size());
        assertEquals(1, carProvider.getAllRecords().size());
    }

    @Test
    void uninitializedSourceIsCreatedOnFirstRead() {
        IDataProvider<Team> provider = createProvider(Team.class, tempDir);
        assertFalse(Files.exists(provider.getDataSourcePath()));

        assertTrue(provider.getAllRecords().isEmpty());

        assertTrue(Files.isRegularFile(provider.getDataSourcePath()));
    }

    @Test
    void rejectsInvalidArguments() {
        IDataProvider<Car> provider = createProvider(Car.class, tempDir);
        Car withoutId = createCar();

        assertThrows(ValidationException.class, () -> provider.saveRecord(null));
        assertThrows(ValidationException.class, () -> provider.updateRecord(null));
        assertThrows(ValidationException.class, () -> provider.deleteRecord(null));
        assertThrows(ValidationException.class, () -> provider.deleteRecord(withoutId));
        assertThrows(ValidationException.class, () -> provider.updateRecord(withoutId));
        assertEquals(Optional.empty(), provider.getRecordById(-1L));
        assertFalse(provider.deleteRecord(-1L));
    }

    @Test
    void wrapsCorruptedSourceIntoDataProviderException() throws Exception {
        IDataProvider<Car> provider = createProvider(Car.class, tempDir);
        Files.createDirectories(provider.getDataSourcePath().getParent());
        Files.writeString(provider.getDataSourcePath(), corruptedContent());

        assertThrows(DataProviderException.class, provider::getAllRecords);
    }

    protected abstract String corruptedContent();
}
