package ru.sfedu.autosport.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.sfedu.autosport.exception.DatabaseIntegrityException;
import ru.sfedu.autosport.exception.EntityNotFoundException;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.model.finance.FinanceCategory;
import ru.sfedu.autosport.model.finance.FinancialTransaction;
import ru.sfedu.autosport.model.finance.TransactionType;
import ru.sfedu.autosport.model.fleet.Car;
import ru.sfedu.autosport.model.fleet.CarRole;
import ru.sfedu.autosport.model.fleet.CarSetup;
import ru.sfedu.autosport.model.fleet.CarStatus;
import ru.sfedu.autosport.model.fleet.SessionType;
import ru.sfedu.autosport.model.fleet.TireCompound;
import ru.sfedu.autosport.model.fleet.TireSet;
import ru.sfedu.autosport.model.fleet.TireUsageRecord;
import ru.sfedu.autosport.model.logistics.LogisticsTransport;
import ru.sfedu.autosport.model.logistics.Supplier;
import ru.sfedu.autosport.model.logistics.SupplyCategory;
import ru.sfedu.autosport.model.logistics.SupplyOrder;
import ru.sfedu.autosport.model.logistics.TransportType;
import ru.sfedu.autosport.model.racing.Race;
import ru.sfedu.autosport.model.racing.RaceEntry;
import ru.sfedu.autosport.model.team.Driver;
import ru.sfedu.autosport.model.team.Engineer;
import ru.sfedu.autosport.model.team.Mechanic;
import ru.sfedu.autosport.model.team.Team;
import ru.sfedu.autosport.model.team.TeamMember;
import ru.sfedu.autosport.provider.jdbc.AutosportDatabase;

/**
 * Negative CRUD tests for every entity managed by {@link AutosportService}:
 * validation failures, missing records, duplicate keys, invalid state transitions
 * and persistence failures. All CRUD tests are marked with the {@code crud} tag.
 */
@Tag("crud")
class ServiceCrudExceptionTest {

    @TempDir
    Path tempDir;

    private AutosportDatabase db;
    private AutosportService service;

    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:file:"
                + tempDir.resolve("crud-errors-h2db").toAbsolutePath().toString().replace('\\', '/');
        db = new AutosportDatabase(url);
        service = new AutosportService(null, db);
    }

    @AfterEach
    void tearDown() {
        if (db != null) {
            db.close();
        }
    }

    @Test
    void createOperationsValidateInputAndRejectDuplicatesAndMissingReferences() {
        Team team = service.createTeam(team("Create Validation Team"));
        assertThrows(ValidationException.class, () -> service.createTeam(null));
        assertThrows(ValidationException.class, () -> service.createTeam(team(" ")));
        Team badYear = team("Bad Year Team");
        badYear.setFoundedYear(1800);
        assertThrows(ValidationException.class, () -> service.createTeam(badYear));
        Team negativeBudget = team("Negative Budget Team");
        negativeBudget.setSeasonBudgetLimit(-1.0);
        assertThrows(ValidationException.class, () -> service.createTeam(negativeBudget));

        assertThrows(EntityNotFoundException.class,
                () -> service.registerTeamMember(9999L, driver("missing.team@example.com", 1)));
        assertThrows(ValidationException.class, () -> service.registerTeamMember(team.getId(), null));
        assertThrows(ValidationException.class,
                () -> service.registerTeamMember(team.getId(), driver("bad-email", 2)));
        Driver driver = service.registerTeamMember(team.getId(), driver("driver@example.com", 3));
        assertThrows(ValidationException.class,
                () -> service.registerTeamMember(team.getId(), driver("DRIVER@example.com", 4)));
        Driver negativeSalary = driver("salary@example.com", 5);
        negativeSalary.setSalary(-1.0);
        assertThrows(ValidationException.class,
                () -> service.registerTeamMember(team.getId(), negativeSalary));

        assertThrows(EntityNotFoundException.class, () -> service.addCar(9999L, car("MISSING-TEAM")));
        assertThrows(ValidationException.class, () -> service.addCar(team.getId(), null));
        assertThrows(ValidationException.class, () -> service.addCar(team.getId(), car(" ")));
        Car badPower = car("BAD-POWER");
        badPower.setHorsePower(0);
        assertThrows(ValidationException.class, () -> service.addCar(team.getId(), badPower));
        Car car = service.addCar(team.getId(), car("CRUD-CH-1"));
        assertThrows(ValidationException.class, () -> service.addCar(team.getId(), car("crud-ch-1")));

        assertThrows(ValidationException.class, () -> service.createRace(null));
        Race badRace = race(1);
        badRace.setLapsCount(0);
        assertThrows(ValidationException.class, () -> service.createRace(badRace));
        Race race = service.createRace(race(1));
        assertThrows(ValidationException.class, () -> service.createRace(race(1)));

        assertThrows(ValidationException.class, () -> service.addSupplier(null));
        Supplier supplierNoCategory = supplier("No Category");
        supplierNoCategory.setSupplyCategory(null);
        assertThrows(ValidationException.class, () -> service.addSupplier(supplierNoCategory));
        assertThrows(ValidationException.class, () -> service.addSupplier(supplier(" ")));
        Supplier supplier = service.addSupplier(supplier("CRUD Supplier"));

        assertThrows(EntityNotFoundException.class,
                () -> service.createSupplyOrder(9999L, supplier.getId(), order("CRUD-O-0")));
        assertThrows(EntityNotFoundException.class,
                () -> service.createSupplyOrder(team.getId(), 9999L, order("CRUD-O-0")));
        assertThrows(ValidationException.class,
                () -> service.createSupplyOrder(team.getId(), supplier.getId(), null));
        SupplyOrder badOrder = order(" ");
        assertThrows(ValidationException.class,
                () -> service.createSupplyOrder(team.getId(), supplier.getId(), badOrder));
        SupplyOrder badOrderCategory = order("CRUD-O-BAD-CAT");
        badOrderCategory.setCategory(null);
        assertThrows(ValidationException.class,
                () -> service.createSupplyOrder(team.getId(), supplier.getId(), badOrderCategory));
        SupplyOrder badOrderDate = order("CRUD-O-BAD-DATE");
        badOrderDate.setOrderDate(null);
        assertThrows(ValidationException.class,
                () -> service.createSupplyOrder(team.getId(), supplier.getId(), badOrderDate));
        SupplyOrder badExpected = order("CRUD-O-BAD-EXP");
        badExpected.setExpectedDeliveryDate(badExpected.getOrderDate().minusDays(1));
        assertThrows(ValidationException.class,
                () -> service.createSupplyOrder(team.getId(), supplier.getId(), badExpected));
        SupplyOrder badActual = order("CRUD-O-BAD-ACT");
        badActual.setActualDeliveryDate(badActual.getOrderDate().minusDays(1));
        assertThrows(ValidationException.class,
                () -> service.createSupplyOrder(team.getId(), supplier.getId(), badActual));
        SupplyOrder badQuantity = order("CRUD-O-BAD-QTY");
        badQuantity.setQuantity(0);
        assertThrows(ValidationException.class,
                () -> service.createSupplyOrder(team.getId(), supplier.getId(), badQuantity));
        SupplyOrder badPrice = order("CRUD-O-BAD-PRICE");
        badPrice.setUnitPrice(-1.0);
        assertThrows(ValidationException.class,
                () -> service.createSupplyOrder(team.getId(), supplier.getId(), badPrice));
        SupplyOrder order = service.createSupplyOrder(team.getId(), supplier.getId(), order("CRUD-O-1"));
        assertThrows(ValidationException.class,
                () -> service.createSupplyOrder(team.getId(), supplier.getId(), order("crud-o-1")));

        assertThrows(EntityNotFoundException.class,
                () -> service.addLogisticsTransport(9999L, null, transport()));
        assertThrows(EntityNotFoundException.class,
                () -> service.addLogisticsTransport(team.getId(), 9999L, transport()));
        assertThrows(ValidationException.class,
                () -> service.addLogisticsTransport(team.getId(), null, null));
        LogisticsTransport badTransportType = transport();
        badTransportType.setTransportType(null);
        assertThrows(ValidationException.class,
                () -> service.addLogisticsTransport(team.getId(), null, badTransportType));
        LogisticsTransport badArrival = transport();
        badArrival.setArrivalDate(badArrival.getDepartureDate().minusDays(1));
        assertThrows(ValidationException.class,
                () -> service.addLogisticsTransport(team.getId(), null, badArrival));
        LogisticsTransport badPassengers = transport();
        badPassengers.setPassengersCount(-1);
        assertThrows(ValidationException.class,
                () -> service.addLogisticsTransport(team.getId(), null, badPassengers));

        assertThrows(ValidationException.class, () -> service.addTireSet(null, null));
        assertThrows(EntityNotFoundException.class,
                () -> service.addTireSet(9999L, tireSet("CRUD-TS-MISSING")));
        TireSet badCode = tireSet(" ");
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), badCode));
        TireSet badCompound = tireSet("CRUD-TS-NO-COMPOUND");
        badCompound.setCompound(null);
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), badCompound));
        TireSet badReceived = tireSet("CRUD-TS-NO-DATE");
        badReceived.setReceivedDate(null);
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), badReceived));
        TireSet badWear = tireSet("CRUD-TS-WEAR");
        badWear.setWearPercent(101.0);
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), badWear));
        TireSet badTread = tireSet("CRUD-TS-TREAD");
        badTread.setTreadDepthMm(-1.0);
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), badTread));
        TireSet badHeat = tireSet("CRUD-TS-HEAT");
        badHeat.setHeatCyclesCount(-1);
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), badHeat));
        TireSet badMileage = tireSet("CRUD-TS-MILEAGE");
        badMileage.setTotalMileageKm(-1.0);
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), badMileage));
        TireSet missingCar = tireSet("CRUD-TS-CAR");
        missingCar.setCarId(9999L);
        assertThrows(EntityNotFoundException.class, () -> service.addTireSet(order.getId(), missingCar));
        service.addTireSet(order.getId(), tireSet("CRUD-TS-1"));
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), tireSet("crud-ts-1")));

        assertThrows(EntityNotFoundException.class,
                () -> service.addFinancialTransaction(9999L, transaction(TransactionType.INCOME, 100.0)));
        assertThrows(ValidationException.class,
                () -> service.addFinancialTransaction(team.getId(), null));
        FinancialTransaction noDate = transaction(TransactionType.INCOME, 100.0);
        noDate.setTransactionDate(null);
        assertThrows(ValidationException.class, () -> service.addFinancialTransaction(team.getId(), noDate));
        FinancialTransaction noType = transaction(TransactionType.INCOME, 100.0);
        noType.setType(null);
        assertThrows(ValidationException.class, () -> service.addFinancialTransaction(team.getId(), noType));
        FinancialTransaction noCategory = transaction(TransactionType.INCOME, 100.0);
        noCategory.setCategory(null);
        assertThrows(ValidationException.class,
                () -> service.addFinancialTransaction(team.getId(), noCategory));
        FinancialTransaction zeroAmount = transaction(TransactionType.INCOME, 0.0);
        assertThrows(ValidationException.class,
                () -> service.addFinancialTransaction(team.getId(), zeroAmount));
        FinancialTransaction missingOrder = transaction(TransactionType.EXPENSE, 100.0);
        missingOrder.setSupplyOrderId(9999L);
        assertThrows(EntityNotFoundException.class,
                () -> service.addFinancialTransaction(team.getId(), missingOrder));

        assertTrue(db.getTeamProvider().getAllRecords().stream()
                .anyMatch(saved -> saved.getId().equals(team.getId())));
        assertTrue(db.getTeamMemberProvider().getAllRecords().stream()
                .anyMatch(saved -> saved.getId().equals(driver.getId())));
        assertTrue(db.getCarProvider().getAllRecords().stream()
                .anyMatch(saved -> saved.getId().equals(car.getId())));
        assertTrue(db.getRaceProvider().getAllRecords().stream()
                .anyMatch(saved -> saved.getId().equals(race.getId())));
        assertThrows(EntityNotFoundException.class, () -> service.getTeamBalance(9999L));
    }

    @Test
    void teamAndMemberCrudRejectInvalidUpdatesAndMissingEntities() {
        Team team = service.createTeam(team("Team A"));
        assertThrows(EntityNotFoundException.class, () -> service.updateTeam(9999L, team("Missing")));
        assertThrows(ValidationException.class, () -> service.updateTeam(team.getId(), null));
        assertThrows(ValidationException.class, () -> service.updateTeam(team.getId(), team(" ")));

        Engineer engineer = service.registerTeamMember(team.getId(), engineer("eng@example.com"));
        Driver driver = service.registerTeamMember(team.getId(), driver("drv@example.com", 7));

        assertThrows(EntityNotFoundException.class,
                () -> service.updateTeamMember(9999L, driver("missing@example.com", 8)));
        assertThrows(ValidationException.class, () -> service.updateTeamMember(driver.getId(), null));
        assertThrows(ValidationException.class,
                () -> service.updateTeamMember(driver.getId(), engineer("drv@example.com")));
        assertThrows(ValidationException.class,
                () -> service.updateTeamMember(driver.getId(), driver("eng@example.com", 9)));
        assertThrows(ValidationException.class,
                () -> service.updateTeamMember(driver.getId(), driver("not-an-email", 10)));

        assertThrows(EntityNotFoundException.class,
                () -> service.assignEngineerSpecialization(9999L, "Chassis", "FIA A", true));
        assertThrows(ValidationException.class,
                () -> service.assignEngineerSpecialization(driver.getId(), "Chassis", "FIA A", true));
        assertThrows(ValidationException.class,
                () -> service.assignEngineerSpecialization(engineer.getId(), " ", "FIA A", true));
        assertThrows(ValidationException.class,
                () -> service.assignEngineerSpecialization(engineer.getId(), "Chassis", " ", true));
    }

    @Test
    void carAndSetupCrudRejectInvalidUpdatesAndMissingEntities() {
        Team team = service.createTeam(team("Car Team"));
        Team otherTeam = service.createTeam(team("Other Car Team"));
        Engineer engineer = service.registerTeamMember(team.getId(), engineer("car.eng@example.com"));
        Engineer otherEngineer = service.registerTeamMember(otherTeam.getId(),
                engineer("other.car.eng@example.com"));
        Engineer inactiveEngineer = service.registerTeamMember(team.getId(),
                engineer("inactive.eng@example.com"));
        inactiveEngineer.setActive(false);
        service.registerTeamMember(team.getId(), driver("car.driver@example.com", 11));

        Car car = service.addCar(team.getId(), car("CAR-CH-1"));
        Car secondCar = service.addCar(team.getId(), car("CAR-CH-2"));
        Car decommissioned = service.addCar(team.getId(), car("CAR-DECOMM"));
        service.decommissionCar(decommissioned.getId());

        assertThrows(EntityNotFoundException.class, () -> service.decommissionCar(9999L));
        assertThrows(ValidationException.class, () -> service.decommissionCar(decommissioned.getId()));
        assertThrows(EntityNotFoundException.class, () -> service.updateCar(9999L, car("CAR-X")));
        assertThrows(ValidationException.class, () -> service.updateCar(car.getId(), null));
        assertThrows(ValidationException.class, () -> service.updateCar(car.getId(), car("car-ch-2")));
        Car invalidCar = car("CAR-INVALID");
        invalidCar.setWeightKg(0.0);
        assertThrows(ValidationException.class, () -> service.updateCar(car.getId(), invalidCar));

        assertThrows(EntityNotFoundException.class,
                () -> service.changeCarConfiguration(9999L, engineer.getId(), setup("Missing")));
        assertThrows(EntityNotFoundException.class,
                () -> service.changeCarConfiguration(car.getId(), 9999L, setup("Missing")));
        assertThrows(ValidationException.class,
                () -> service.changeCarConfiguration(decommissioned.getId(), engineer.getId(), setup("X")));
        assertThrows(ValidationException.class,
                () -> service.changeCarConfiguration(car.getId(), otherEngineer.getId(), setup("X")));
        assertThrows(ValidationException.class,
                () -> service.changeCarConfiguration(car.getId(), inactiveEngineer.getId(), setup("X")));
        assertThrows(ValidationException.class,
                () -> service.changeCarConfiguration(car.getId(), engineer.getId(), null));
        CarSetup badTrack = setup(" ");
        assertThrows(ValidationException.class,
                () -> service.changeCarConfiguration(car.getId(), engineer.getId(), badTrack));
        CarSetup badCompound = setup("Fast");
        badCompound.setTireCompound(null);
        assertThrows(ValidationException.class,
                () -> service.changeCarConfiguration(car.getId(), engineer.getId(), badCompound));
        CarSetup badPressure = setup("Fast");
        badPressure.setRearTirePressurePsi(0.0);
        assertThrows(ValidationException.class,
                () -> service.changeCarConfiguration(car.getId(), engineer.getId(), badPressure));
        CarSetup badRideHeight = setup("Fast");
        badRideHeight.setRideHeightMm(0.0);
        assertThrows(ValidationException.class,
                () -> service.changeCarConfiguration(car.getId(), engineer.getId(), badRideHeight));

        CarSetup savedSetup = service.changeCarConfiguration(car.getId(), engineer.getId(), setup("Base"));
        CarSetup secondSetup = service.changeCarConfiguration(secondCar.getId(), engineer.getId(), setup("Second"));
        service.decommissionCar(secondCar.getId());

        assertThrows(EntityNotFoundException.class, () -> service.updateCarSetup(9999L, setup("Missing")));
        assertThrows(ValidationException.class, () -> service.updateCarSetup(savedSetup.getId(), null));
        assertThrows(ValidationException.class,
                () -> service.updateCarSetup(secondSetup.getId(), setup("Decommissioned")));
        CarSetup wrongEngineer = setup("Wrong engineer");
        wrongEngineer.setEngineerId(otherEngineer.getId());
        assertThrows(ValidationException.class,
                () -> service.updateCarSetup(savedSetup.getId(), wrongEngineer));
        CarSetup inactiveOwner = setup("Inactive engineer");
        inactiveOwner.setEngineerId(inactiveEngineer.getId());
        assertThrows(ValidationException.class,
                () -> service.updateCarSetup(savedSetup.getId(), inactiveOwner));
        CarSetup missingEngineer = setup("Missing engineer");
        missingEngineer.setEngineerId(9999L);
        assertThrows(EntityNotFoundException.class,
                () -> service.updateCarSetup(savedSetup.getId(), missingEngineer));
        CarSetup invalidSetup = setup("Fast");
        invalidSetup.setFrontTirePressurePsi(0.0);
        assertThrows(ValidationException.class,
                () -> service.updateCarSetup(savedSetup.getId(), invalidSetup));
        assertThrows(ValidationException.class,
                () -> service.updateCarSetup(savedSetup.getId(), new CarSetup()));
    }

    @Test
    void raceAndEntryCrudRejectInvalidTransitionsAndMissingEntities() {
        Team team = service.createTeam(team("Race Team"));
        Team otherTeam = service.createTeam(team("Other Race Team"));
        Driver driver = service.registerTeamMember(team.getId(), driver("race1@example.com", 21));
        Driver secondDriver = service.registerTeamMember(team.getId(), driver("race2@example.com", 22));
        Driver otherTeamDriver = service.registerTeamMember(otherTeam.getId(),
                driver("race3@example.com", 23));
        Engineer engineer = service.registerTeamMember(team.getId(), engineer("race.eng@example.com"));
        Driver uncleared = driver("uncleared@example.com", 24);
        uncleared.setMedicalCleared(false);
        service.registerTeamMember(team.getId(), uncleared);
        Car car = service.addCar(team.getId(), car("RACE-CH-1"));
        Car secondCar = service.addCar(team.getId(), car("RACE-CH-2"));

        assertThrows(ValidationException.class, () -> service.createRace(null));
        assertThrows(ValidationException.class, () -> service.createRace(race(0)));
        Race race = service.createRace(race(1));
        Race otherRace = service.createRace(race(2));
        assertThrows(ValidationException.class, () -> service.createRace(race(1)));
        assertThrows(EntityNotFoundException.class, () -> service.updateRace(9999L, race(3)));
        assertThrows(ValidationException.class, () -> service.updateRace(race.getId(), null));
        assertThrows(ValidationException.class, () -> service.updateRace(race.getId(), race(2)));
        Race invalidRace = race(4);
        invalidRace.setTrackLengthKm(0.0);
        assertThrows(ValidationException.class, () -> service.updateRace(race.getId(), invalidRace));

        assertThrows(EntityNotFoundException.class,
                () -> service.enterRace(9999L, driver.getId(), car.getId()));
        assertThrows(EntityNotFoundException.class,
                () -> service.enterRace(race.getId(), 9999L, car.getId()));
        assertThrows(EntityNotFoundException.class,
                () -> service.enterRace(race.getId(), driver.getId(), 9999L));
        assertThrows(ValidationException.class,
                () -> service.enterRace(race.getId(), engineer.getId(), car.getId()));
        assertThrows(ValidationException.class,
                () -> service.enterRace(race.getId(), uncleared.getId(), secondCar.getId()));
        assertThrows(ValidationException.class,
                () -> service.enterRace(race.getId(), otherTeamDriver.getId(), car.getId()));

        RaceEntry entry = service.enterRace(race.getId(), driver.getId(), car.getId());
        assertThrows(ValidationException.class,
                () -> service.enterRace(race.getId(), driver.getId(), secondCar.getId()));
        assertThrows(ValidationException.class,
                () -> service.enterRace(race.getId(), secondDriver.getId(), car.getId()));
        RaceEntry secondEntry = service.enterRace(race.getId(), secondDriver.getId(), secondCar.getId());

        assertThrows(EntityNotFoundException.class,
                () -> service.updateRaceEntry(9999L, 1, "1:30.000", 0));
        assertThrows(ValidationException.class,
                () -> service.updateRaceEntry(entry.getId(), 0, "1:30.000", 0));
        assertThrows(ValidationException.class,
                () -> service.updateRaceEntry(entry.getId(), 1, "1:30.000", -1));

        assertThrows(EntityNotFoundException.class,
                () -> service.recordRaceResult(9999L, entry.getId(), 1, "1:30.000", 0, true, null));
        assertThrows(EntityNotFoundException.class,
                () -> service.recordRaceResult(race.getId(), 9999L, 1, "1:30.000", 0, true, null));
        assertThrows(ValidationException.class,
                () -> service.recordRaceResult(otherRace.getId(), entry.getId(), 1, "1:30.000", 0, true, null));
        assertThrows(ValidationException.class,
                () -> service.recordRaceResult(race.getId(), entry.getId(), 1, "1:30.000", -1, true, null));
        assertThrows(ValidationException.class,
                () -> service.recordRaceResult(race.getId(), entry.getId(), 0, "1:30.000", 0, true, null));
        assertThrows(ValidationException.class,
                () -> service.recordRaceResult(race.getId(), entry.getId(), 1, "1:30.000", 0, true, "Flat tire"));
        assertThrows(ValidationException.class,
                () -> service.recordRaceResult(race.getId(), entry.getId(), 0, null, 0, false, " "));
        service.recordRaceResult(race.getId(), entry.getId(), 1, "1:30.000", 1, true, null);
        assertThrows(ValidationException.class,
                () -> service.recordRaceResult(race.getId(), entry.getId(), 2, "1:31.000", 1, true, null));
        assertThrows(ValidationException.class,
                () -> service.recordRaceResult(race.getId(), secondEntry.getId(), 1, "1:31.000", 1, true, null));
        assertThrows(ValidationException.class,
                () -> service.recordRaceResult(race.getId(), secondEntry.getId(), 0, null, 0, false, " "));
    }

    @Test
    void maintenanceCrudRejectInvalidTransitionsAndMissingEntities() {
        Team team = service.createTeam(team("Maintenance Team"));
        Team otherTeam = service.createTeam(team("Other Maintenance Team"));
        Engineer engineer = service.registerTeamMember(team.getId(), engineer("mnt.eng@example.com"));
        Mechanic mechanic = service.registerTeamMember(team.getId(), mechanic("mnt.mec@example.com"));
        Mechanic otherMechanic = service.registerTeamMember(otherTeam.getId(),
                mechanic("other.mnt.mec@example.com"));
        Mechanic inactiveMechanic = service.registerTeamMember(team.getId(),
                mechanic("inactive.mnt.mec@example.com"));
        inactiveMechanic.setActive(false);
        Car car = service.addCar(team.getId(), car("MNT-CH-1"));
        Car decommissioned = service.addCar(team.getId(), car("MNT-CH-2"));
        service.decommissionCar(decommissioned.getId());
        LocalDate today = LocalDate.now();

        assertThrows(EntityNotFoundException.class,
                () -> service.planMaintenance(9999L, "Inspection", today, "Missing car"));
        assertThrows(ValidationException.class,
                () -> service.planMaintenance(decommissioned.getId(), "Inspection", today, "Decommissioned"));
        assertThrows(ValidationException.class,
                () -> service.planMaintenance(car.getId(), " ", today, "Blank type"));
        assertThrows(ValidationException.class,
                () -> service.planMaintenance(car.getId(), "Inspection", null, "No date"));
        var record = service.planMaintenance(car.getId(), "Inspection", today, "Initial work");

        assertThrows(EntityNotFoundException.class,
                () -> service.updateMaintenanceRecord(9999L, "Inspection", today, "Missing"));
        assertThrows(ValidationException.class,
                () -> service.updateMaintenanceRecord(record.getId(), " ", today, "Blank type"));
        assertThrows(ValidationException.class,
                () -> service.updateMaintenanceRecord(record.getId(), "Inspection", null, "No date"));

        assertThrows(EntityNotFoundException.class,
                () -> service.performMaintenance(9999L, mechanic.getId(), today, "Done", true, 1.0, 0.0));
        assertThrows(ValidationException.class,
                () -> service.performMaintenance(record.getId(), engineer.getId(), today, "Done", true, 1.0, 0.0));
        assertThrows(ValidationException.class,
                () -> service.performMaintenance(record.getId(), otherMechanic.getId(), today, "Done", true, 1.0, 0.0));
        assertThrows(ValidationException.class,
                () -> service.performMaintenance(record.getId(), inactiveMechanic.getId(), today, "Done", true, 1.0, 0.0));
        assertThrows(ValidationException.class,
                () -> service.performMaintenance(record.getId(), mechanic.getId(), null, "Done", true, 1.0, 0.0));
        assertThrows(ValidationException.class,
                () -> service.performMaintenance(record.getId(), mechanic.getId(), today.minusDays(1),
                        "Done", true, 1.0, 0.0));
        assertThrows(ValidationException.class,
                () -> service.performMaintenance(record.getId(), mechanic.getId(), today, " ", true, 1.0, 0.0));
        assertThrows(ValidationException.class,
                () -> service.performMaintenance(record.getId(), mechanic.getId(), today, "Done", true, 0.0, 0.0));
        assertThrows(ValidationException.class,
                () -> service.performMaintenance(record.getId(), mechanic.getId(), today, "Done", true, 1.0, -1.0));

        service.performMaintenance(record.getId(), mechanic.getId(), today, "Done", true, 1.0, 0.0);
        assertThrows(ValidationException.class,
                () -> service.updateMaintenanceRecord(record.getId(), "Inspection", today, "Already completed"));
        assertThrows(ValidationException.class,
                () -> service.performMaintenance(record.getId(), mechanic.getId(), today, "Done", true, 1.0, 0.0));
    }

    @Test
    void financeSupplierAndLogisticsCrudRejectInvalidDataAndMissingEntities() {
        Team team = service.createTeam(team("Finance Team"));
        Race race = service.createRace(race(1));

        assertThrows(EntityNotFoundException.class,
                () -> service.addFinancialTransaction(9999L, transaction(TransactionType.INCOME, 100.0)));
        assertThrows(ValidationException.class,
                () -> service.addFinancialTransaction(team.getId(), null));
        FinancialTransaction noDate = transaction(TransactionType.INCOME, 100.0);
        noDate.setTransactionDate(null);
        assertThrows(ValidationException.class, () -> service.addFinancialTransaction(team.getId(), noDate));
        FinancialTransaction zeroAmount = transaction(TransactionType.INCOME, 0.0);
        assertThrows(ValidationException.class, () -> service.addFinancialTransaction(team.getId(), zeroAmount));
        FinancialTransaction missingOrder = transaction(TransactionType.EXPENSE, 100.0);
        missingOrder.setSupplyOrderId(9999L);
        assertThrows(EntityNotFoundException.class,
                () -> service.addFinancialTransaction(team.getId(), missingOrder));

        FinancialTransaction savedTransaction =
                service.addFinancialTransaction(team.getId(), transaction(TransactionType.INCOME, 100.0));
        assertThrows(EntityNotFoundException.class,
                () -> service.updateFinancialTransaction(9999L, transaction(TransactionType.INCOME, 50.0)));
        assertThrows(ValidationException.class,
                () -> service.updateFinancialTransaction(savedTransaction.getId(), null));
        FinancialTransaction badUpdateDate = transaction(TransactionType.INCOME, 50.0);
        badUpdateDate.setTransactionDate(null);
        assertThrows(ValidationException.class,
                () -> service.updateFinancialTransaction(savedTransaction.getId(), badUpdateDate));
        FinancialTransaction badUpdateType = transaction(TransactionType.INCOME, 50.0);
        badUpdateType.setType(null);
        assertThrows(ValidationException.class,
                () -> service.updateFinancialTransaction(savedTransaction.getId(), badUpdateType));
        FinancialTransaction badUpdateCategory = transaction(TransactionType.INCOME, 50.0);
        badUpdateCategory.setCategory(null);
        assertThrows(ValidationException.class,
                () -> service.updateFinancialTransaction(savedTransaction.getId(), badUpdateCategory));
        assertThrows(ValidationException.class,
                () -> service.updateFinancialTransaction(savedTransaction.getId(),
                        transaction(TransactionType.INCOME, 0.0)));
        FinancialTransaction badUpdateOrder = transaction(TransactionType.INCOME, 50.0);
        badUpdateOrder.setSupplyOrderId(9999L);
        assertThrows(EntityNotFoundException.class,
                () -> service.updateFinancialTransaction(savedTransaction.getId(), badUpdateOrder));

        assertThrows(ValidationException.class, () -> service.addSupplier(null));
        Supplier supplierNoCategory = supplier("No Category");
        supplierNoCategory.setSupplyCategory(null);
        assertThrows(ValidationException.class, () -> service.addSupplier(supplierNoCategory));
        assertThrows(ValidationException.class, () -> service.addSupplier(supplier(" ")));
        Supplier supplier = service.addSupplier(supplier("Finance Supplier"));
        assertThrows(EntityNotFoundException.class, () -> service.updateSupplier(9999L, supplier("Missing")));
        assertThrows(ValidationException.class, () -> service.updateSupplier(supplier.getId(), null));
        assertThrows(ValidationException.class, () -> service.updateSupplier(supplier.getId(), supplier(" ")));
        Supplier invalidSupplierUpdate = supplier("Invalid");
        invalidSupplierUpdate.setSupplyCategory(null);
        assertThrows(ValidationException.class,
                () -> service.updateSupplier(supplier.getId(), invalidSupplierUpdate));

        assertThrows(EntityNotFoundException.class,
                () -> service.createSupplyOrder(9999L, supplier.getId(), order("ORD-MISSING-TEAM")));
        assertThrows(EntityNotFoundException.class,
                () -> service.createSupplyOrder(team.getId(), 9999L, order("ORD-MISSING-SUPPLIER")));
        assertThrows(ValidationException.class,
                () -> service.createSupplyOrder(team.getId(), supplier.getId(), null));
        SupplyOrder invalidOrder = order("ORD-INVALID");
        invalidOrder.setQuantity(0);
        assertThrows(ValidationException.class,
                () -> service.createSupplyOrder(team.getId(), supplier.getId(), invalidOrder));
        SupplyOrder orderOne = service.createSupplyOrder(team.getId(), supplier.getId(), order("ORD-1"));
        SupplyOrder orderTwo = service.createSupplyOrder(team.getId(), supplier.getId(), order("ORD-2"));
        assertThrows(ValidationException.class,
                () -> service.createSupplyOrder(team.getId(), supplier.getId(), order("ord-1")));

        assertThrows(EntityNotFoundException.class,
                () -> service.updateSupplyOrder(9999L, order("ORD-3")));
        assertThrows(ValidationException.class, () -> service.updateSupplyOrder(orderOne.getId(), null));
        SupplyOrder updateBlankNumber = order(" ");
        assertThrows(ValidationException.class,
                () -> service.updateSupplyOrder(orderOne.getId(), updateBlankNumber));
        SupplyOrder updateNoCategory = order("ORD-1-U");
        updateNoCategory.setCategory(null);
        assertThrows(ValidationException.class,
                () -> service.updateSupplyOrder(orderOne.getId(), updateNoCategory));
        SupplyOrder updateNoDate = order("ORD-1-U");
        updateNoDate.setOrderDate(null);
        assertThrows(ValidationException.class,
                () -> service.updateSupplyOrder(orderOne.getId(), updateNoDate));
        SupplyOrder updateExpected = order("ORD-1-U");
        updateExpected.setExpectedDeliveryDate(updateExpected.getOrderDate().minusDays(1));
        assertThrows(ValidationException.class,
                () -> service.updateSupplyOrder(orderOne.getId(), updateExpected));
        SupplyOrder updateActual = order("ORD-1-U");
        updateActual.setActualDeliveryDate(updateActual.getOrderDate().minusDays(1));
        assertThrows(ValidationException.class,
                () -> service.updateSupplyOrder(orderOne.getId(), updateActual));
        SupplyOrder updateQuantity = order("ORD-1-U");
        updateQuantity.setQuantity(0);
        assertThrows(ValidationException.class,
                () -> service.updateSupplyOrder(orderOne.getId(), updateQuantity));
        SupplyOrder updatePrice = order("ORD-1-U");
        updatePrice.setUnitPrice(-1.0);
        assertThrows(ValidationException.class,
                () -> service.updateSupplyOrder(orderOne.getId(), updatePrice));
        assertThrows(ValidationException.class,
                () -> service.updateSupplyOrder(orderOne.getId(), order("ord-2")));
        assertTrue(orderTwo.getId() > 0);

        assertThrows(EntityNotFoundException.class,
                () -> service.addLogisticsTransport(9999L, race.getId(), transport()));
        assertThrows(EntityNotFoundException.class,
                () -> service.addLogisticsTransport(team.getId(), 9999L, transport()));
        assertThrows(ValidationException.class,
                () -> service.addLogisticsTransport(team.getId(), race.getId(), null));
        LogisticsTransport noTransportType = transport();
        noTransportType.setTransportType(null);
        assertThrows(ValidationException.class,
                () -> service.addLogisticsTransport(team.getId(), race.getId(), noTransportType));
        LogisticsTransport noDeparture = transport();
        noDeparture.setDepartureLocation(" ");
        assertThrows(ValidationException.class,
                () -> service.addLogisticsTransport(team.getId(), race.getId(), noDeparture));
        LogisticsTransport noDestination = transport();
        noDestination.setDestinationLocation(" ");
        assertThrows(ValidationException.class,
                () -> service.addLogisticsTransport(team.getId(), race.getId(), noDestination));
        LogisticsTransport noDepartureDate = transport();
        noDepartureDate.setDepartureDate(null);
        assertThrows(ValidationException.class,
                () -> service.addLogisticsTransport(team.getId(), race.getId(), noDepartureDate));
        LogisticsTransport badArrival = transport();
        badArrival.setArrivalDate(badArrival.getDepartureDate().minusDays(1));
        assertThrows(ValidationException.class,
                () -> service.addLogisticsTransport(team.getId(), race.getId(), badArrival));
        LogisticsTransport negativePassengers = transport();
        negativePassengers.setPassengersCount(-1);
        assertThrows(ValidationException.class,
                () -> service.addLogisticsTransport(team.getId(), race.getId(), negativePassengers));
        LogisticsTransport savedTransport = service.addLogisticsTransport(team.getId(), race.getId(), transport());

        assertThrows(EntityNotFoundException.class,
                () -> service.updateLogisticsTransport(9999L, transport()));
        assertThrows(ValidationException.class,
                () -> service.updateLogisticsTransport(savedTransport.getId(), null));
        LogisticsTransport updateNoType = transport();
        updateNoType.setTransportType(null);
        assertThrows(ValidationException.class,
                () -> service.updateLogisticsTransport(savedTransport.getId(), updateNoType));
        LogisticsTransport updateNoDeparture = transport();
        updateNoDeparture.setDepartureLocation(" ");
        assertThrows(ValidationException.class,
                () -> service.updateLogisticsTransport(savedTransport.getId(), updateNoDeparture));
        LogisticsTransport updateTransportNoDate = transport();
        updateTransportNoDate.setDepartureDate(null);
        assertThrows(ValidationException.class,
                () -> service.updateLogisticsTransport(savedTransport.getId(), updateTransportNoDate));
        LogisticsTransport updateArrival = transport();
        updateArrival.setArrivalDate(updateArrival.getDepartureDate().minusDays(1));
        assertThrows(ValidationException.class,
                () -> service.updateLogisticsTransport(savedTransport.getId(), updateArrival));
        LogisticsTransport updatePassengers = transport();
        updatePassengers.setPassengersCount(-1);
        assertThrows(ValidationException.class,
                () -> service.updateLogisticsTransport(savedTransport.getId(), updatePassengers));
    }

    @Test
    void tireCrudRejectInvalidDataAndMissingEntities() {
        Team team = service.createTeam(team("Tire Team"));
        Supplier supplier = service.addSupplier(supplier("Tire Supplier"));
        SupplyOrder order = service.createSupplyOrder(team.getId(), supplier.getId(), order("TIRE-ORD-1"));
        Car car = service.addCar(team.getId(), car("TIRE-CH-1"));
        Car decommissioned = service.addCar(team.getId(), car("TIRE-CH-2"));
        service.decommissionCar(decommissioned.getId());

        assertThrows(ValidationException.class, () -> service.addTireSet(null, null));
        assertThrows(EntityNotFoundException.class,
                () -> service.addTireSet(9999L, tireSet("TIRE-MISSING-ORDER")));
        TireSet invalidCode = tireSet(" ");
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), invalidCode));
        TireSet invalidCompound = tireSet("TIRE-NO-COMPOUND");
        invalidCompound.setCompound(null);
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), invalidCompound));
        TireSet invalidReceived = tireSet("TIRE-NO-DATE");
        invalidReceived.setReceivedDate(null);
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), invalidReceived));
        TireSet invalidWear = tireSet("TIRE-WEAR");
        invalidWear.setWearPercent(-1.0);
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), invalidWear));
        TireSet invalidTread = tireSet("TIRE-TREAD");
        invalidTread.setTreadDepthMm(-1.0);
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), invalidTread));
        TireSet invalidHeat = tireSet("TIRE-HEAT");
        invalidHeat.setHeatCyclesCount(-1);
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), invalidHeat));
        TireSet invalidMileage = tireSet("TIRE-MILEAGE");
        invalidMileage.setTotalMileageKm(-1.0);
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), invalidMileage));
        TireSet invalidCar = tireSet("TIRE-CAR");
        invalidCar.setCarId(9999L);
        assertThrows(EntityNotFoundException.class, () -> service.addTireSet(order.getId(), invalidCar));

        TireSet tireSet = service.addTireSet(order.getId(), tireSet("TIRE-1"));
        TireSet secondTireSet = service.addTireSet(order.getId(), tireSet("TIRE-2"));
        assertThrows(ValidationException.class, () -> service.addTireSet(order.getId(), tireSet("tire-1")));

        assertThrows(EntityNotFoundException.class,
                () -> service.assignTireSetToCar(9999L, car.getId()));
        assertThrows(EntityNotFoundException.class,
                () -> service.assignTireSetToCar(tireSet.getId(), 9999L));
        assertThrows(ValidationException.class,
                () -> service.assignTireSetToCar(tireSet.getId(), decommissioned.getId()));

        assertThrows(EntityNotFoundException.class,
                () -> service.updateTireSet(9999L, tireSet("TIRE-MISSING")));
        assertThrows(ValidationException.class, () -> service.updateTireSet(tireSet.getId(), null));
        assertThrows(ValidationException.class,
                () -> service.updateTireSet(tireSet.getId(), tireSet(" ")));
        TireSet updateNoCompound = tireSet("TIRE-U");
        updateNoCompound.setCompound(null);
        assertThrows(ValidationException.class,
                () -> service.updateTireSet(tireSet.getId(), updateNoCompound));
        TireSet updateNoDate = tireSet("TIRE-U");
        updateNoDate.setReceivedDate(null);
        assertThrows(ValidationException.class,
                () -> service.updateTireSet(tireSet.getId(), updateNoDate));
        TireSet updateWear = tireSet("TIRE-U");
        updateWear.setWearPercent(101.0);
        assertThrows(ValidationException.class,
                () -> service.updateTireSet(tireSet.getId(), updateWear));
        TireSet updateTread = tireSet("TIRE-U");
        updateTread.setTreadDepthMm(-1.0);
        assertThrows(ValidationException.class,
                () -> service.updateTireSet(tireSet.getId(), updateTread));
        TireSet updateHeat = tireSet("TIRE-U");
        updateHeat.setHeatCyclesCount(-1);
        assertThrows(ValidationException.class,
                () -> service.updateTireSet(tireSet.getId(), updateHeat));
        TireSet updateMileage = tireSet("TIRE-U");
        updateMileage.setTotalMileageKm(-1.0);
        assertThrows(ValidationException.class,
                () -> service.updateTireSet(tireSet.getId(), updateMileage));
        assertThrows(ValidationException.class,
                () -> service.updateTireSet(tireSet.getId(), tireSet("tire-2")));
        TireSet updateMissingCar = tireSet("TIRE-U");
        updateMissingCar.setCarId(9999L);
        assertThrows(EntityNotFoundException.class,
                () -> service.updateTireSet(tireSet.getId(), updateMissingCar));
        assertTrue(secondTireSet.getId() > 0);

        assertThrows(EntityNotFoundException.class,
                () -> service.recordTireUsage(9999L, null, usage()));
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(tireSet.getId(), null, null));
        TireUsageRecord noSession = usage();
        noSession.setSessionType(null);
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(tireSet.getId(), null, noSession));
        TireUsageRecord noUsageDate = usage();
        noUsageDate.setUsageDate(null);
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(tireSet.getId(), null, noUsageDate));
        TireUsageRecord zeroStint = usage();
        zeroStint.setStintOrder(0);
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(tireSet.getId(), null, zeroStint));
        TireUsageRecord negativeLaps = usage();
        negativeLaps.setLapsCompleted(-1);
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(tireSet.getId(), null, negativeLaps));
        TireUsageRecord negativeDistance = usage();
        negativeDistance.setDistanceKm(-1.0);
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(tireSet.getId(), null, negativeDistance));
        TireUsageRecord badWearBefore = usage();
        badWearBefore.setWearBeforePercent(-1.0);
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(tireSet.getId(), null, badWearBefore));
        TireUsageRecord badWearAfter = usage();
        badWearAfter.setWearAfterPercent(101.0);
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(tireSet.getId(), null, badWearAfter));
        TireUsageRecord decreasingWear = usage();
        decreasingWear.setWearBeforePercent(30.0);
        decreasingWear.setWearAfterPercent(20.0);
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(tireSet.getId(), null, decreasingWear));
        TireUsageRecord negativeHeat = usage();
        negativeHeat.setHeatCyclesAdded(-1);
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(tireSet.getId(), null, negativeHeat));
        assertThrows(EntityNotFoundException.class,
                () -> service.recordTireUsage(tireSet.getId(), 9999L, usage()));

        Driver driver = service.registerTeamMember(team.getId(), driver("tire.driver@example.com", 31));
        Race race = service.createRace(race(1));
        RaceEntry entry = service.enterRace(race.getId(), driver.getId(), car.getId());
        TireUsageRecord usageOne = service.recordTireUsage(tireSet.getId(), entry.getId(), usage());
        TireUsageRecord secondStint = usage();
        secondStint.setStintOrder(2);
        TireUsageRecord usageTwo = service.recordTireUsage(tireSet.getId(), entry.getId(), secondStint);
        assertThrows(ValidationException.class,
                () -> service.updateTireUsage(usageTwo.getId(), usage()));

        assertThrows(EntityNotFoundException.class,
                () -> service.updateTireUsage(9999L, usage()));
        assertThrows(ValidationException.class, () -> service.updateTireUsage(usageOne.getId(), null));
        TireUsageRecord updateNoSession = usage();
        updateNoSession.setSessionType(null);
        assertThrows(ValidationException.class,
                () -> service.updateTireUsage(usageOne.getId(), updateNoSession));
        TireUsageRecord updateUsageNoDate = usage();
        updateUsageNoDate.setUsageDate(null);
        assertThrows(ValidationException.class,
                () -> service.updateTireUsage(usageOne.getId(), updateUsageNoDate));
        TireUsageRecord updateZeroStint = usage();
        updateZeroStint.setStintOrder(0);
        assertThrows(ValidationException.class,
                () -> service.updateTireUsage(usageOne.getId(), updateZeroStint));
        TireUsageRecord updateNegativeDistance = usage();
        updateNegativeDistance.setDistanceKm(-1.0);
        assertThrows(ValidationException.class,
                () -> service.updateTireUsage(usageOne.getId(), updateNegativeDistance));
        TireUsageRecord updateBadWear = usage();
        updateBadWear.setWearAfterPercent(101.0);
        assertThrows(ValidationException.class,
                () -> service.updateTireUsage(usageOne.getId(), updateBadWear));
        TireUsageRecord updateDecreasingWear = usage();
        updateDecreasingWear.setWearBeforePercent(30.0);
        updateDecreasingWear.setWearAfterPercent(20.0);
        assertThrows(ValidationException.class,
                () -> service.updateTireUsage(usageOne.getId(), updateDecreasingWear));
        TireUsageRecord updateHeatCycles = usage();
        updateHeatCycles.setHeatCyclesAdded(-1);
        assertThrows(ValidationException.class,
                () -> service.updateTireUsage(usageOne.getId(), updateHeatCycles));
        TireUsageRecord updateMissingEntry = usage();
        updateMissingEntry.setRaceEntryId(9999L);
        assertThrows(EntityNotFoundException.class,
                () -> service.updateTireUsage(usageOne.getId(), updateMissingEntry));

        TireUsageRecord discarding = usage();
        discarding.setStintOrder(3);
        discarding.setWearBeforePercent(0.0);
        discarding.setWearAfterPercent(100.0);
        service.recordTireUsage(tireSet.getId(), null, discarding);
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(tireSet.getId(), null, usage()));
        assertThrows(ValidationException.class,
                () -> service.assignTireSetToCar(tireSet.getId(), car.getId()));
    }

    @Test
    void deleteOperationsRejectMissingEntitiesForAllCrudTypes() {
        assertThrows(EntityNotFoundException.class, () -> service.deleteTeam(9999L));
        assertThrows(EntityNotFoundException.class, () -> service.removeTeamMember(9999L));
        assertThrows(EntityNotFoundException.class, () -> service.deleteCar(9999L));
        assertThrows(EntityNotFoundException.class, () -> service.deleteCarSetup(9999L));
        assertThrows(EntityNotFoundException.class, () -> service.deleteRace(9999L));
        assertThrows(EntityNotFoundException.class, () -> service.deleteRaceEntry(9999L));
        assertThrows(EntityNotFoundException.class, () -> service.deleteMaintenanceRecord(9999L));
        assertThrows(EntityNotFoundException.class, () -> service.deleteFinancialTransaction(9999L));
        assertThrows(EntityNotFoundException.class, () -> service.deleteSupplyOrder(9999L));
        assertThrows(EntityNotFoundException.class, () -> service.deleteSupplier(9999L));
        assertThrows(EntityNotFoundException.class, () -> service.deleteLogisticsTransport(9999L));
        assertThrows(EntityNotFoundException.class, () -> service.deleteTireSet(9999L));
        assertThrows(EntityNotFoundException.class, () -> service.deleteTireUsage(9999L));

        assertTrue(db.getTeamProvider().getAllRecords().isEmpty());
        assertTrue(db.getTeamMemberProvider().getAllRecords().isEmpty());
        assertTrue(db.getCarProvider().getAllRecords().isEmpty());
        assertTrue(db.getCarSetupProvider().getAllRecords().isEmpty());
        assertTrue(db.getRaceProvider().getAllRecords().isEmpty());
        assertTrue(db.getRaceEntryProvider().getAllRecords().isEmpty());
        assertTrue(db.getMaintenanceRecordProvider().getAllRecords().isEmpty());
        assertTrue(db.getFinancialTransactionProvider().getAllRecords().isEmpty());
        assertTrue(db.getSupplierProvider().getAllRecords().isEmpty());
        assertTrue(db.getSupplyOrderProvider().getAllRecords().isEmpty());
        assertTrue(db.getLogisticsTransportProvider().getAllRecords().isEmpty());
        assertTrue(db.getTireSetProvider().getAllRecords().isEmpty());
        assertTrue(db.getTireUsageRecordProvider().getAllRecords().isEmpty());
    }

    @Test
    void persistenceFailuresArePropagatedFromCrudOperations() {
        db.close();
        assertThrows(DatabaseIntegrityException.class, () -> service.createTeam(team("Closed Database Team")));
    }

    private Team team(String name) {
        Team team = new Team();
        team.setName(name);
        team.setBaseLocation("Rostov-on-Don");
        team.setFoundedYear(2015);
        team.setChampionshipCategory("Touring");
        team.setBaseCurrency("RUB");
        team.setSeasonBudgetLimit(5_000_000.0);
        return team;
    }

    private Driver driver(String email, int racingNumber) {
        Driver driver = new Driver();
        fillMember(driver, email);
        driver.setLicenseNumber("FIA-RU-2026-" + racingNumber);
        driver.setLicenseExpiryDate(LocalDate.now().plusYears(2));
        driver.setRacingNumber(racingNumber);
        driver.setWeightKg(68.5);
        driver.setPreferredTireCompound(TireCompound.SOFT);
        driver.setMedicalCleared(true);
        return driver;
    }

    private Engineer engineer(String email) {
        Engineer engineer = new Engineer();
        fillMember(engineer, email);
        engineer.setSpecialization("Chassis");
        engineer.setCertificationLevel("FIA Grade A");
        engineer.setTireSpecialist(true);
        return engineer;
    }

    private Mechanic mechanic(String email) {
        Mechanic mechanic = new Mechanic();
        fillMember(mechanic, email);
        mechanic.setPitStopRole("Wheel gun");
        mechanic.setAssignedGarageBay(2);
        mechanic.setToolCertification("Safety");
        return mechanic;
    }

    private void fillMember(TeamMember member, String email) {
        member.setFirstName("Alexey");
        member.setLastName("Smirnov");
        member.setMiddleName("Dmitrievich");
        member.setBirthDate(LocalDate.of(2000, 5, 15));
        member.setNationality("RU");
        member.setPhone("+7-900-100-01-03");
        member.setEmail(email);
        member.setHireDate(LocalDate.of(2023, 1, 10));
        member.setExperienceYears(6);
        member.setSalary(250_000.0);
        member.setActive(true);
    }

    private Car car(String chassis) {
        Car car = new Car();
        car.setChassisNumber(chassis);
        car.setModel("Formula Touring F1");
        car.setManufacturer("Autosport Engineering");
        car.setEngineModel("V6 Turbo Hybrid");
        car.setHorsePower(750);
        car.setWeightKg(798.0);
        car.setMileageKm(100.0);
        car.setRole(CarRole.RACE_CAR);
        return car;
    }

    private CarSetup setup(String track) {
        CarSetup setup = new CarSetup();
        setup.setTrackType(track);
        setup.setTireCompound(TireCompound.SOFT);
        setup.setFrontTirePressurePsi(22.5);
        setup.setRearTirePressurePsi(21.0);
        setup.setFrontCamberDeg(-2.0);
        setup.setRearCamberDeg(-1.5);
        setup.setFrontWingAngle(10.0);
        setup.setRearWingAngle(15.0);
        setup.setRideHeightMm(65.0);
        return setup;
    }

    private Race race(int round) {
        Race race = new Race();
        race.setChampionshipName("Autosport Touring Championship");
        race.setRoundNumber(round);
        race.setName("Rostov Grand Prix");
        race.setCountry("Russia");
        race.setTrackLocation("Rostov Raceway");
        race.setTrackLengthKm(4.2);
        race.setLapsCount(52);
        race.setRaceDate(LocalDate.now().plusDays(5));
        race.setTrackTempC(28.0);
        race.setMandatoryPitStops(1);
        return race;
    }

    private Supplier supplier(String companyName) {
        Supplier supplier = new Supplier();
        supplier.setCompanyName(companyName);
        supplier.setSupplyCategory(SupplyCategory.TIRES);
        supplier.setContactPerson("John Doe");
        supplier.setPhone("+1-000-000");
        supplier.setEmail("supplier@example.com");
        supplier.setCountry("UK");
        supplier.setContractNumber("SUP-1");
        return supplier;
    }

    private SupplyOrder order(String number) {
        SupplyOrder order = new SupplyOrder();
        order.setOrderNumber(number);
        order.setCategory(SupplyCategory.TIRES);
        order.setOrderDate(LocalDate.now());
        order.setExpectedDeliveryDate(LocalDate.now().plusDays(5));
        order.setItemDescription("Tires");
        order.setQuantity(2);
        order.setUnitPrice(1000.0);
        return order;
    }

    private LogisticsTransport transport() {
        LogisticsTransport transport = new LogisticsTransport();
        transport.setTransportType(TransportType.CAR_TRANSPORTER_TRUCK);
        transport.setDepartureLocation("Rostov-on-Don");
        transport.setDestinationLocation("Moscow");
        transport.setDepartureDate(LocalDate.now());
        transport.setArrivalDate(LocalDate.now().plusDays(1));
        transport.setPassengersCount(5);
        return transport;
    }

    private TireSet tireSet(String code) {
        TireSet tireSet = new TireSet();
        tireSet.setSetCode(code);
        tireSet.setCompound(TireCompound.SOFT);
        tireSet.setReceivedDate(LocalDate.now());
        tireSet.setTreadDepthMm(7.0);
        return tireSet;
    }

    private TireUsageRecord usage() {
        TireUsageRecord usage = new TireUsageRecord();
        usage.setSessionType(SessionType.RACE);
        usage.setUsageDate(LocalDate.now());
        usage.setStintOrder(1);
        usage.setLapsCompleted(10);
        usage.setDistanceKm(42.0);
        usage.setWearBeforePercent(0.0);
        usage.setWearAfterPercent(20.0);
        usage.setHeatCyclesAdded(2);
        return usage;
    }

    private FinancialTransaction transaction(TransactionType type, double amount) {
        FinancialTransaction transaction = new FinancialTransaction();
        transaction.setTransactionDate(LocalDate.now());
        transaction.setType(type);
        transaction.setCategory(type == TransactionType.INCOME
                ? FinanceCategory.SPONSORSHIP : FinanceCategory.PARTS_AND_TIRES);
        transaction.setAmount(amount);
        transaction.setCurrency("RUB");
        transaction.setInvoiceNumber("INV-" + System.nanoTime());
        transaction.setDescription("Test transaction");
        return transaction;
    }
}
