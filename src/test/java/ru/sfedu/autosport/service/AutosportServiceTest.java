package ru.sfedu.autosport.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.sfedu.autosport.exception.EntityNotFoundException;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.model.finance.FinanceCategory;
import ru.sfedu.autosport.model.finance.FinancialTransaction;
import ru.sfedu.autosport.model.finance.TransactionType;
import ru.sfedu.autosport.model.fleet.Car;
import ru.sfedu.autosport.model.fleet.CarRole;
import ru.sfedu.autosport.model.fleet.CarSetup;
import ru.sfedu.autosport.model.fleet.CarStatus;
import ru.sfedu.autosport.model.fleet.MaintenanceRecord;
import ru.sfedu.autosport.model.fleet.MaintenanceStatus;
import ru.sfedu.autosport.model.fleet.SessionType;
import ru.sfedu.autosport.model.fleet.TireCompound;
import ru.sfedu.autosport.model.fleet.TireSet;
import ru.sfedu.autosport.model.fleet.TireSetStatus;
import ru.sfedu.autosport.model.fleet.TireUsageRecord;
import ru.sfedu.autosport.model.logistics.DeliveryStatus;
import ru.sfedu.autosport.model.logistics.Supplier;
import ru.sfedu.autosport.model.logistics.SupplyCategory;
import ru.sfedu.autosport.model.logistics.SupplyOrder;
import ru.sfedu.autosport.model.racing.Race;
import ru.sfedu.autosport.model.racing.RaceEntry;
import ru.sfedu.autosport.model.team.Driver;
import ru.sfedu.autosport.model.team.Engineer;
import ru.sfedu.autosport.model.team.Mechanic;
import ru.sfedu.autosport.model.team.Team;
import ru.sfedu.autosport.model.team.TeamMember;

class AutosportServiceTest {

    private AutosportService service;

    @BeforeEach
    void setUp() {
        service = new AutosportService();
    }

    @Test
    void teamAndMemberLifecycleWorksAndValidatesInput() {
        Team team = service.createTeam(newTeam("Alpha Racing"));
        assertNotNull(team.getId());
        assertEquals(0.0, team.getCurrentBalance(), 0.0001);

        Engineer engineer = service.registerTeamMember(team.getId(), newEngineer("engineer@example.com"));
        assertNotNull(engineer.getId());
        assertEquals(team.getId(), engineer.getTeamId());
        assertTrue(engineer.isActive());
        assertTrue(service.getMemberById(engineer.getId()).isPresent());

        service.assignEngineerSpecialization(engineer.getId(), "Aerodynamics", "FIA Grade A", false);
        assertEquals("Aerodynamics", engineer.getSpecialization());
        assertEquals("FIA Grade A", engineer.getCertificationLevel());
        assertFalse(engineer.isTireSpecialist());

        Engineer duplicate = newEngineer("ENGINEER@example.com");
        assertThrows(ValidationException.class, () -> service.registerTeamMember(team.getId(), duplicate));

        Driver driver = service.registerTeamMember(team.getId(), newDriver("driver@example.com", 7));
        Driver changed = newDriver("driver@example.com", 7);
        changed.setFirstName("Updated");
        changed.setLastName("Driver");
        TeamMember updated = service.updateTeamMember(driver.getId(), changed);
        assertEquals("Updated", updated.getFirstName());
        assertEquals(driver.getId(), updated.getId());
        assertEquals(team.getId(), updated.getTeamId());
        assertTrue(updated.isActive());

        assertThrows(ValidationException.class, () -> service.assignEngineerSpecialization(
                driver.getId(), "Tyres", "FIA Grade B", true));

        assertTrue(service.removeTeamMember(driver.getId()));
        assertTrue(service.getMemberById(driver.getId()).isEmpty());
        assertFalse(updated.isActive());
        assertThrows(EntityNotFoundException.class, () -> service.removeTeamMember(driver.getId()));
    }

    @Test
    void invalidTeamAndMemberDataIsRejected() {
        Team invalidTeam = newTeam("");
        assertThrows(ValidationException.class, () -> service.createTeam(invalidTeam));
        assertThrows(ValidationException.class, () -> service.createTeam(null));
        assertThrows(EntityNotFoundException.class, () -> service.registerTeamMember(999L, newEngineer("a@b.com")));

        Team team = service.createTeam(newTeam("Bravo Racing"));
        Engineer invalidEmail = newEngineer("not-an-email");
        assertThrows(ValidationException.class, () -> service.registerTeamMember(team.getId(), invalidEmail));

        Driver negativeSalary = newDriver("neg@example.com", 10);
        negativeSalary.setSalary(-1.0);
        assertThrows(ValidationException.class, () -> service.registerTeamMember(team.getId(), negativeSalary));

        Driver futureBirth = newDriver("future@example.com", 11);
        futureBirth.setBirthDate(LocalDate.now().plusDays(1));
        assertThrows(ValidationException.class, () -> service.registerTeamMember(team.getId(), futureBirth));
    }

    @Test
    void carSetupVersionsAreSavedAndValidationRulesApplied() {
        Team team = service.createTeam(newTeam("Setup Team"));
        Engineer engineer = service.registerTeamMember(team.getId(), newEngineer("setup.eng@example.com"));
        Car car = service.addCar(team.getId(), newCar("CH-001"));
        assertEquals(CarStatus.READY, car.getStatus());
        assertEquals(team.getId(), car.getTeamId());

        CarSetup first = service.changeCarConfiguration(car.getId(), engineer.getId(), newSetup("Monza"));
        CarSetup second = service.changeCarConfiguration(car.getId(), engineer.getId(), newSetup("Monaco"));
        assertEquals("v1", first.getVersionTag());
        assertEquals("v2", second.getVersionTag());
        assertEquals(2, service.getCarSetups(car.getId()).size());
        assertEquals(first.getId(), service.getCarSetups(car.getId()).get(0).getId());
        assertEquals(second.getId(), service.getCarSetups(car.getId()).get(1).getId());

        Team otherTeam = service.createTeam(newTeam("Other Team"));
        Engineer otherEngineer = service.registerTeamMember(otherTeam.getId(), newEngineer("other.eng@example.com"));
        assertThrows(ValidationException.class,
                () -> service.changeCarConfiguration(car.getId(), otherEngineer.getId(), newSetup("Spa")));

        assertThrows(ValidationException.class, () -> service.changeCarConfiguration(
                car.getId(), engineer.getId(), new CarSetup()));

        service.decommissionCar(car.getId());
        assertEquals(CarStatus.DECOMMISSIONED, car.getStatus());
        assertThrows(ValidationException.class, () -> service.decommissionCar(car.getId()));
        assertThrows(ValidationException.class,
                () -> service.changeCarConfiguration(car.getId(), engineer.getId(), newSetup("Spa")));
    }

    @Test
    void enterRaceChecksCarReadinessAndDriverClearance() {
        Team team = service.createTeam(newTeam("Race Team"));
        Driver driver = service.registerTeamMember(team.getId(), newDriver("race.driver@example.com", 44));
        Car car = service.addCar(team.getId(), newCar("CH-044"));
        Race race = service.createRace(newRace("Round 1", LocalDate.now().plusDays(7)));

        RaceEntry entry = service.enterRace(race.getId(), driver.getId(), car.getId());
        assertNotNull(entry.getId());
        assertEquals(1, entry.getGridPosition());
        assertEquals(race.getId(), entry.getRaceId());
        assertEquals(driver.getId(), entry.getDriverId());
        assertEquals(car.getId(), entry.getCarId());

        assertThrows(ValidationException.class, () -> service.enterRace(race.getId(), driver.getId(), car.getId()));

        Car secondCar = service.addCar(team.getId(), newCar("CH-045"));
        assertThrows(ValidationException.class, () -> service.enterRace(race.getId(), driver.getId(), secondCar.getId()));

        Driver notCleared = newDriver("not.cleared@example.com", 45);
        notCleared.setMedicalCleared(false);
        service.registerTeamMember(team.getId(), notCleared);
        Car thirdCar = service.addCar(team.getId(), newCar("CH-046"));
        assertThrows(ValidationException.class,
                () -> service.enterRace(race.getId(), notCleared.getId(), thirdCar.getId()));

        Driver expired = newDriver("expired@example.com", 46);
        expired.setLicenseExpiryDate(LocalDate.now().minusDays(1));
        service.registerTeamMember(team.getId(), expired);
        assertFalse(service.checkDriverClearance(expired, LocalDate.now().plusDays(7)));

        Car damagedCar = service.addCar(team.getId(), newCar("CH-047"));
        damagedCar.setStatus(CarStatus.DAMAGED);
        Driver otherDriver = service.registerTeamMember(team.getId(), newDriver("other.driver@example.com", 47));
        assertThrows(ValidationException.class,
                () -> service.enterRace(race.getId(), otherDriver.getId(), damagedCar.getId()));

        assertFalse(service.checkCarReadiness(damagedCar));
        assertTrue(service.checkCarReadiness(car));
        assertFalse(service.checkDriverClearance(driver, LocalDate.now().plusYears(10)));
    }

    @Test
    void raceResultsCalculatePointsAndUpdateDriverStatistics() {
        Team team = service.createTeam(newTeam("Points Team"));
        Driver firstDriver = service.registerTeamMember(team.getId(), newDriver("p1@example.com", 1));
        Driver secondDriver = service.registerTeamMember(team.getId(), newDriver("p2@example.com", 2));
        Driver thirdDriver = service.registerTeamMember(team.getId(), newDriver("p3@example.com", 3));
        Car firstCar = service.addCar(team.getId(), newCar("P-001"));
        Car secondCar = service.addCar(team.getId(), newCar("P-002"));
        Car thirdCar = service.addCar(team.getId(), newCar("P-003"));
        Race race = service.createRace(newRace("Points Round", LocalDate.now().plusDays(3)));

        RaceEntry firstEntry = service.enterRace(race.getId(), firstDriver.getId(), firstCar.getId());
        RaceEntry secondEntry = service.enterRace(race.getId(), secondDriver.getId(), secondCar.getId());
        RaceEntry thirdEntry = service.enterRace(race.getId(), thirdDriver.getId(), thirdCar.getId());
        assertEquals(3, thirdEntry.getGridPosition());

        RaceEntry winner = service.recordRaceResult(race.getId(), firstEntry.getId(), 1, "1:20.100", 1, true, null);
        assertTrue(winner.isFinished());
        assertEquals(25, winner.getPointsEarned());
        assertEquals(25, firstDriver.getTotalPoints());
        assertEquals(1, firstDriver.getWinsCount());

        assertThrows(ValidationException.class,
                () -> service.recordRaceResult(race.getId(), secondEntry.getId(), 1, "1:21.000", 1, true, null));
        assertThrows(ValidationException.class,
                () -> service.recordRaceResult(race.getId(), firstEntry.getId(), 2, "1:20.200", 1, true, null));

        RaceEntry second = service.recordRaceResult(race.getId(), secondEntry.getId(), 2, "1:20.500", 2, true, null);
        assertEquals(18, second.getPointsEarned());
        assertEquals(18, secondDriver.getTotalPoints());

        RaceEntry retired = service.recordRaceResult(race.getId(), thirdEntry.getId(), 0, null, 0, false, "Engine failure");
        assertFalse(retired.isFinished());
        assertEquals(0, retired.getFinishPosition());
        assertEquals(0, retired.getPointsEarned());
        assertEquals("Engine failure", retired.getDnfReason());
        assertThrows(ValidationException.class,
                () -> service.recordRaceResult(race.getId(), thirdEntry.getId(), 3, "1:22.000", 1, true, null));
        assertThrows(ValidationException.class,
                () -> service.recordRaceResult(race.getId(), thirdEntry.getId(), 0, null, 0, false, " "));

        assertEquals(25, service.calculatePoints(1));
        assertEquals(18, service.calculatePoints(2));
        assertEquals(1, service.calculatePoints(10));
        assertEquals(0, service.calculatePoints(11));
        assertThrows(ValidationException.class, () -> service.calculatePoints(0));

        Map<String, Object> report = service.buildDriverPerformanceReport(firstDriver.getId());
        assertEquals(1, report.get("races"));
        assertEquals(1L, report.get("wins"));
        assertEquals(1L, report.get("podiums"));
        assertEquals(25, report.get("totalPoints"));
        assertEquals(1.0, report.get("averageFinishPosition"));
    }

    @Test
    void maintenanceFlowUpdatesCarBalanceAndHistory() {
        Team team = service.createTeam(newTeam("Maintenance Team"));
        Mechanic mechanic = service.registerTeamMember(team.getId(), newMechanic("mech@example.com"));
        Car car = service.addCar(team.getId(), newCar("M-001"));
        Car otherCar = service.addCar(team.getId(), newCar("M-002"));

        FinancialTransaction income = new FinancialTransaction();
        income.setTransactionDate(LocalDate.now());
        income.setType(TransactionType.INCOME);
        income.setCategory(FinanceCategory.SPONSORSHIP);
        income.setAmount(100_000.0);
        income.setInvoiceNumber("INC-1");
        income.setDescription("Sponsorship");
        service.addFinancialTransaction(team.getId(), income);
        assertEquals(100_000.0, service.getTeamBalance(team.getId()), 0.0001);

        LocalDate scheduled = LocalDate.now().minusDays(2);
        MaintenanceRecord record = service.planMaintenance(car.getId(), "Brake service", scheduled, "Replace pads");
        MaintenanceRecord otherRecord = service.planMaintenance(otherCar.getId(), "Oil check", scheduled, "Check oil");
        assertEquals(MaintenanceStatus.PLANNED, record.getStatus());
        assertEquals(2, service.viewMaintenanceHistory(null).size());
        List<MaintenanceRecord> filtered = service.viewMaintenanceHistory(car.getId());
        assertEquals(1, filtered.size());
        assertEquals(record.getId(), filtered.get(0).getId());
        assertTrue(service.viewMaintenanceHistory(999L).isEmpty());

        car.setStatus(CarStatus.IN_MAINTENANCE);
        LocalDate completed = LocalDate.now().minusDays(1);
        MaintenanceRecord performed = service.performMaintenance(record.getId(), mechanic.getId(), completed,
                "Replaced front pads", true, 3.5, 15_000.0);
        assertEquals(MaintenanceStatus.COMPLETED, performed.getStatus());
        assertEquals(mechanic.getId(), performed.getMechanicId());
        assertTrue(performed.isWheelAlignmentChecked());
        assertEquals(3.5, performed.getLaborHours(), 0.0001);
        assertEquals(CarStatus.READY, car.getStatus());
        assertEquals(85_000.0, service.getTeamBalance(team.getId()), 0.0001);
        assertEquals(15_000.0, service.calculateTotalCarCosts(car.getId()), 0.0001);
        assertThrows(ValidationException.class, () -> service.performMaintenance(record.getId(), mechanic.getId(),
                completed, "Repeat", true, 1.0, 100.0));

        LocalDate lateScheduled = LocalDate.now().plusDays(2);
        MaintenanceRecord future = service.planMaintenance(otherCar.getId(), "Future", lateScheduled, "Future work");
        assertThrows(ValidationException.class, () -> service.performMaintenance(future.getId(), mechanic.getId(),
                LocalDate.now(), "Done too early", false, 1.0, 0.0));
        assertNotNull(otherRecord.getId());
        assertEquals(2, service.viewMaintenanceHistory(otherCar.getId()).size());
        assertThrows(EntityNotFoundException.class, () -> service.planMaintenance(999L, "X", scheduled, "X"));
    }

    @Test
    void logisticsTiresAndAnalyticsProduceConsistentResults() {
        Team team = service.createTeam(newTeam("Analytics Team"));
        Driver driver = service.registerTeamMember(team.getId(), newDriver("analytics.driver@example.com", 88));
        Engineer engineer = service.registerTeamMember(team.getId(), newEngineer("analytics.eng@example.com"));
        Mechanic mechanic = service.registerTeamMember(team.getId(), newMechanic("analytics.mech@example.com"));
        Car car = service.addCar(team.getId(), newCar("A-001"));
        service.changeCarConfiguration(car.getId(), engineer.getId(), newSetup("Silverstone"));
        Race race = service.createRace(newRace("Analytics Round", LocalDate.now().plusDays(5)));
        RaceEntry entry = service.enterRace(race.getId(), driver.getId(), car.getId());
        service.recordRaceResult(race.getId(), entry.getId(), 1, "1:25.000", 2, true, null);

        Supplier supplier = new Supplier();
        supplier.setCompanyName("Tire Supply");
        supplier.setSupplyCategory(SupplyCategory.TIRES);
        supplier.setContactPerson("John Doe");
        supplier.setPhone("+1-000-000");
        supplier.setEmail("supplier@example.com");
        supplier.setCountry("UK");
        supplier.setContractNumber("C-1");
        service.addSupplier(supplier);

        SupplyOrder order = new SupplyOrder();
        order.setOrderNumber("O-1");
        order.setCategory(SupplyCategory.TIRES);
        order.setOrderDate(LocalDate.now().minusDays(10));
        order.setExpectedDeliveryDate(LocalDate.now().minusDays(5));
        order.setActualDeliveryDate(LocalDate.now().minusDays(4));
        order.setItemDescription("Slick tires");
        order.setQuantity(4);
        order.setUnitPrice(10_000.0);
        order.setStatus(DeliveryStatus.DELIVERED);
        SupplyOrder createdOrder = service.createSupplyOrder(team.getId(), supplier.getId(), order);
        assertEquals(40_000.0, createdOrder.getTotalAmount(), 0.0001);
        assertEquals(1, service.getAllSupplyOrders().size());
        assertEquals(1, service.getAllSuppliers().size());

        TireSet tireSet = new TireSet();
        tireSet.setSetCode("TS-1");
        tireSet.setCompound(TireCompound.SOFT);
        tireSet.setReceivedDate(LocalDate.now().minusDays(4));
        tireSet.setTreadDepthMm(7.2);
        TireSet savedTires = service.addTireSet(createdOrder.getId(), tireSet);
        assertEquals(TireSetStatus.NEW, savedTires.getStatus());
        service.assignTireSetToCar(savedTires.getId(), car.getId());

        TireUsageRecord firstUsage = new TireUsageRecord();
        firstUsage.setSessionType(SessionType.RACE);
        firstUsage.setUsageDate(LocalDate.now());
        firstUsage.setStintOrder(1);
        firstUsage.setLapsCompleted(20);
        firstUsage.setDistanceKm(80.0);
        firstUsage.setWearBeforePercent(0.0);
        firstUsage.setWearAfterPercent(42.0);
        firstUsage.setHeatCyclesAdded(3);
        firstUsage.setAvgTrackTempC(30.0);
        service.recordTireUsage(savedTires.getId(), entry.getId(), firstUsage);
        assertEquals(TireSetStatus.IN_USE, savedTires.getStatus());
        assertEquals(42.0, savedTires.getWearPercent(), 0.0001);
        assertEquals(80.0, savedTires.getTotalMileageKm(), 0.0001);
        assertEquals(3, savedTires.getHeatCyclesCount());
        assertEquals(1, service.getTireUsages(savedTires.getId()).size());

        TireUsageRecord duplicateStint = new TireUsageRecord();
        duplicateStint.setSessionType(SessionType.RACE);
        duplicateStint.setUsageDate(LocalDate.now());
        duplicateStint.setStintOrder(1);
        duplicateStint.setLapsCompleted(1);
        duplicateStint.setDistanceKm(1.0);
        duplicateStint.setWearBeforePercent(42.0);
        duplicateStint.setWearAfterPercent(43.0);
        duplicateStint.setHeatCyclesAdded(1);
        duplicateStint.setAvgTrackTempC(30.0);
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(savedTires.getId(), entry.getId(), duplicateStint));

        TireUsageRecord wornOut = new TireUsageRecord();
        wornOut.setSessionType(SessionType.PRACTICE);
        wornOut.setUsageDate(LocalDate.now().plusDays(1));
        wornOut.setStintOrder(2);
        wornOut.setLapsCompleted(20);
        wornOut.setDistanceKm(80.0);
        wornOut.setWearBeforePercent(42.0);
        wornOut.setWearAfterPercent(100.0);
        wornOut.setHeatCyclesAdded(2);
        wornOut.setAvgTrackTempC(32.0);
        service.recordTireUsage(savedTires.getId(), null, wornOut);
        assertEquals(TireSetStatus.DISCARDED, savedTires.getStatus());
        assertThrows(ValidationException.class,
                () -> service.recordTireUsage(savedTires.getId(), null, duplicateStint));
        assertThrows(ValidationException.class,
                () -> service.assignTireSetToCar(savedTires.getId(), car.getId()));

        MaintenanceRecord maintenance = service.planMaintenance(car.getId(), "Repair", LocalDate.now().minusDays(1), "Fix");
        service.performMaintenance(maintenance.getId(), mechanic.getId(), LocalDate.now(), "Fixed", true, 2.0, 15_000.0);
        assertEquals(55_000.0, service.calculateTotalCarCosts(car.getId()), 0.0001);

        String report = service.buildAnalyticsReport(team.getId());
        assertTrue(report.contains("Analytics Team"));
        assertTrue(report.contains("total car costs: 55000.0"));
        assertTrue(report.contains("Driver: Alexey Smirnov"));
        assertFalse(report.contains("null"));
        assertTrue(service.getAllLogisticsTransports().isEmpty());
    }

    @Test
    void readOperationsReturnEmptyOptionalsForMissingEntities() {
        assertTrue(service.getTeamById(1L).isEmpty());
        assertTrue(service.getCarById(1L).isEmpty());
        assertTrue(service.getRaceById(1L).isEmpty());
        assertTrue(service.getTireSetById(1L).isEmpty());
        assertThrows(EntityNotFoundException.class, () -> service.getTeamBalance(1L));
        assertThrows(EntityNotFoundException.class, () -> service.getRaceEntries(1L));
    }

    private Team newTeam(String name) {
        Team team = new Team();
        team.setName(name);
        team.setBaseLocation("Rostov-on-Don");
        team.setFoundedYear(2015);
        team.setChampionshipCategory("Touring");
        team.setBaseCurrency("RUB");
        team.setSeasonBudgetLimit(5_000_000.0);
        return team;
    }

    private Engineer newEngineer(String email) {
        Engineer engineer = new Engineer();
        fillMember(engineer, "Ivan", "Petrov", email);
        return engineer;
    }

    private Mechanic newMechanic(String email) {
        Mechanic mechanic = new Mechanic();
        fillMember(mechanic, "Sergey", "Sidorov", email);
        mechanic.setPitStopRole("Front-left wheel");
        mechanic.setAssignedGarageBay(1);
        mechanic.setToolCertification("FIA");
        return mechanic;
    }

    private Driver newDriver(String email, int racingNumber) {
        Driver driver = new Driver();
        fillMember(driver, "Alexey", "Smirnov", email);
        driver.setLicenseNumber("FIA-RU-" + racingNumber);
        driver.setLicenseExpiryDate(LocalDate.now().plusYears(2));
        driver.setRacingNumber(racingNumber);
        driver.setWeightKg(70.0);
        driver.setPreferredTireCompound(TireCompound.MEDIUM);
        driver.setMedicalCleared(true);
        return driver;
    }

    private void fillMember(TeamMember member, String firstName, String lastName, String email) {
        member.setFirstName(firstName);
        member.setLastName(lastName);
        member.setMiddleName("Testovich");
        member.setBirthDate(LocalDate.of(1995, 5, 15));
        member.setNationality("RU");
        member.setPhone("+7-900-000-00-00");
        member.setEmail(email);
        member.setHireDate(LocalDate.of(2020, 1, 10));
        member.setExperienceYears(5);
        member.setSalary(100_000.0);
        member.setActive(true);
    }

    private Car newCar(String chassis) {
        Car car = new Car();
        car.setChassisNumber(chassis);
        car.setModel("Touring Car");
        car.setManufacturer("Autosport");
        car.setEngineModel("V6");
        car.setHorsePower(500);
        car.setWeightKg(900.0);
        car.setMileageKm(100.0);
        car.setRole(CarRole.RACE_CAR);
        return car;
    }

    private CarSetup newSetup(String track) {
        CarSetup setup = new CarSetup();
        setup.setTrackType(track);
        setup.setTireCompound(TireCompound.SOFT);
        setup.setFrontTirePressurePsi(22.0);
        setup.setRearTirePressurePsi(21.0);
        setup.setFrontCamberDeg(-2.0);
        setup.setRearCamberDeg(-1.5);
        setup.setFrontWingAngle(10.0);
        setup.setRearWingAngle(15.0);
        setup.setRideHeightMm(65.0);
        return setup;
    }

    private Race newRace(String name, LocalDate date) {
        Race race = new Race();
        race.setChampionshipName("Championship");
        race.setRoundNumber(1);
        race.setName(name);
        race.setCountry("Russia");
        race.setTrackLocation("Track");
        race.setTrackLengthKm(4.0);
        race.setLapsCount(50);
        race.setRaceDate(date);
        race.setTrackTempC(25.0);
        race.setMandatoryPitStops(1);
        return race;
    }
}
