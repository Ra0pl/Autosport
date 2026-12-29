package ru.sfedu.autosport.provider.jdbc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.sfedu.autosport.exception.DatabaseIntegrityException;
import ru.sfedu.autosport.exception.EntityNotFoundException;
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
import ru.sfedu.autosport.service.AutosportService;

/**
 * Integration tests for the relational H2 schema, JDBC providers, relations,
 * integrity constraints and file persistence.
 */
@Tag("crud")
class H2DatabaseTest {

    private static String fileUrl(Path dir) {
        return "jdbc:h2:file:" + dir.resolve("h2db").toAbsolutePath().toString().replace('\\', '/');
    }

    private Team team(String name) {
        Team team = new Team();
        team.setName(name);
        team.setBaseLocation("Rostov-on-Don");
        team.setFoundedYear(2010);
        team.setChampionshipCategory("Touring");
        team.setBaseCurrency("RUB");
        team.setSeasonBudgetLimit(10_000_000.0);
        team.setCurrentBalance(0.0);
        return team;
    }

    private Driver driver(long teamId, String email) {
        Driver driver = new Driver();
        fillMember(driver, teamId, email);
        driver.setLicenseNumber("FIA-RU-2026-044");
        driver.setLicenseExpiryDate(LocalDate.of(2028, 12, 31));
        driver.setRacingNumber(44);
        driver.setWeightKg(68.5);
        driver.setPreferredTireCompound(TireCompound.SOFT);
        driver.setTotalPoints(25);
        driver.setWinsCount(1);
        driver.setMedicalCleared(true);
        return driver;
    }

    private Engineer engineer(long teamId, String email) {
        Engineer engineer = new Engineer();
        fillMember(engineer, teamId, email);
        engineer.setSpecialization("Chassis");
        engineer.setCertificationLevel("FIA Grade A");
        engineer.setTireSpecialist(true);
        return engineer;
    }

    private Mechanic mechanic(long teamId, String email) {
        Mechanic mechanic = new Mechanic();
        fillMember(mechanic, teamId, email);
        mechanic.setPitStopRole("Wheel gun");
        mechanic.setAssignedGarageBay(2);
        mechanic.setToolCertification("Safety");
        return mechanic;
    }

    private void fillMember(TeamMember member, long teamId, String email) {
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
        member.setTeamId(teamId);
    }

    private Car car(long teamId, String chassis) {
        Car car = new Car();
        car.setChassisNumber(chassis);
        car.setModel("Formula Touring F1");
        car.setManufacturer("Autosport Engineering");
        car.setEngineModel("V6 Turbo Hybrid");
        car.setHorsePower(750);
        car.setWeightKg(798.0);
        car.setMileageKm(1200.5);
        car.setRole(CarRole.RACE_CAR);
        car.setStatus(CarStatus.READY);
        car.setTeamId(teamId);
        return car;
    }

    private Race race(String name) {
        Race race = new Race();
        race.setChampionshipName("Autosport Touring Championship");
        race.setRoundNumber(1);
        race.setName(name);
        race.setCountry("Russia");
        race.setTrackLocation("Rostov Raceway");
        race.setTrackLengthKm(4.2);
        race.setLapsCount(52);
        race.setRaceDate(LocalDate.of(2026, 12, 29));
        race.setTrackTempC(31.5);
        race.setMandatoryPitStops(1);
        return race;
    }

    @Test
    void schemaContainsAllThirteenTablesAndCrudWorksForEveryEntity(@TempDir Path tempDir) throws Exception {
        try (AutosportDatabase db = new AutosportDatabase(fileUrl(tempDir))) {
            try (Statement st = db.getH2Database().getConnection().createStatement();
                 ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES "
                         + "WHERE TABLE_SCHEMA = 'PUBLIC' AND TABLE_TYPE = 'BASE TABLE'")) {
                rs.next();
                assertEquals(13, rs.getInt(1));
            }

            Team team = db.getTeamProvider().saveRecord(team("Autosport Test Team"));
            assertNotNull(team.getId());
            assertTrue(team.getId() > 0);

            Engineer engineer = (Engineer) db.getTeamMemberProvider()
                    .saveRecord(engineer(team.getId(), "eng@test.example"));
            Mechanic mechanic = (Mechanic) db.getTeamMemberProvider()
                    .saveRecord(mechanic(team.getId(), "mec@test.example"));
            Driver driver = (Driver) db.getTeamMemberProvider()
                    .saveRecord(driver(team.getId(), "drv@test.example"));
            assertTrue(db.getTeamMemberProvider().getRecordById(driver.getId()).orElseThrow() instanceof Driver);
            assertTrue(db.getTeamMemberProvider().getRecordById(engineer.getId()).orElseThrow() instanceof Engineer);

            Car car = db.getCarProvider().saveRecord(car(team.getId(), "AUT-TEST-001"));
            assertNotNull(car.getId());

            CarSetup setup = new CarSetup();
            setup.setVersionTag("monza");
            setup.setTrackType("high speed");
            setup.setTireCompound(TireCompound.SOFT);
            setup.setFrontTirePressurePsi(22.5);
            setup.setRearTirePressurePsi(21.0);
            setup.setFrontCamberDeg(-2.5);
            setup.setRearCamberDeg(-1.8);
            setup.setFrontWingAngle(75.0);
            setup.setRearWingAngle(80.0);
            setup.setRideHeightMm(60.0);
            setup.setCreatedAt(LocalDateTime.of(2026, 12, 29, 12, 34, 56));
            setup.setCarId(car.getId());
            setup.setEngineerId(engineer.getId());
            setup = db.getCarSetupProvider().saveRecord(setup);
            assertEquals("monza", db.getCarSetupProvider().getRecordById(setup.getId()).orElseThrow().getVersionTag());

            MaintenanceRecord maintenance = new MaintenanceRecord();
            maintenance.setCarId(car.getId());
            maintenance.setMechanicId(mechanic.getId());
            maintenance.setMaintenanceType("Inspection");
            maintenance.setScheduledDate(LocalDate.of(2026, 12, 20));
            maintenance.setCompletedDate(LocalDate.of(2026, 12, 21));
            maintenance.setWorkDescription("Brakes");
            maintenance.setWheelAlignmentChecked(true);
            maintenance.setLaborHours(4.5);
            maintenance.setStatus(MaintenanceStatus.COMPLETED);
            maintenance = db.getMaintenanceRecordProvider().saveRecord(maintenance);

            Supplier supplier = new Supplier();
            supplier.setCompanyName("Pirelli Test");
            supplier.setSupplyCategory(SupplyCategory.TIRES);
            supplier.setContactPerson("Marco Rossi");
            supplier.setPhone("+39-000");
            supplier.setEmail("supply@test.example");
            supplier.setCountry("Italy");
            supplier.setContractNumber("SUP-01");
            supplier = db.getSupplierProvider().saveRecord(supplier);

            SupplyOrder order = new SupplyOrder();
            order.setOrderNumber("ORD-TEST-001");
            order.setCategory(SupplyCategory.TIRES);
            order.setOrderDate(LocalDate.of(2026, 12, 1));
            order.setExpectedDeliveryDate(LocalDate.of(2026, 12, 10));
            order.setActualDeliveryDate(LocalDate.of(2026, 12, 9));
            order.setItemDescription("Soft slick set");
            order.setQuantity(2);
            order.setUnitPrice(12000.0);
            order.setStatus(DeliveryStatus.DELIVERED);
            order.setTeamId(team.getId());
            order.setSupplierId(supplier.getId());
            order = db.getSupplyOrderProvider().saveRecord(order);

            FinancialTransaction transaction = new FinancialTransaction();
            transaction.setTransactionDate(LocalDate.of(2026, 12, 20));
            transaction.setType(TransactionType.EXPENSE);
            transaction.setCategory(FinanceCategory.MAINTENANCE);
            transaction.setAmount(45_000.0);
            transaction.setCurrency("RUB");
            transaction.setInvoiceNumber("INV-001");
            transaction.setDescription("Brake pads");
            transaction.setTeamId(team.getId());
            transaction.setSupplyOrderId(order.getId());
            transaction = db.getFinancialTransactionProvider().saveRecord(transaction);

            Race race = db.getRaceProvider().saveRecord(race("Rostov Grand Prix"));

            RaceEntry entry = new RaceEntry();
            entry.setRegistrationDate(LocalDateTime.of(2026, 12, 25, 10, 0));
            entry.setGridPosition(1);
            entry.setFinishPosition(1);
            entry.setBestLapTime("1:32.456");
            entry.setPitStopsCount(1);
            entry.setPointsEarned(25);
            entry.setFinished(true);
            entry.setRaceId(race.getId());
            entry.setDriverId(driver.getId());
            entry.setCarId(car.getId());
            entry = db.getRaceEntryProvider().saveRecord(entry);

            TireSet tireSet = new TireSet();
            tireSet.setSetCode("TS-TEST-001");
            tireSet.setCompound(TireCompound.SOFT);
            tireSet.setReceivedDate(LocalDate.of(2026, 12, 5));
            tireSet.setWearPercent(10.0);
            tireSet.setTreadDepthMm(7.0);
            tireSet.setHeatCyclesCount(1);
            tireSet.setTotalMileageKm(100.0);
            tireSet.setStatus(TireSetStatus.IN_USE);
            tireSet.setCarId(car.getId());
            tireSet.setSupplyOrderId(order.getId());
            tireSet.setMaintenanceRecordIds(List.of(maintenance.getId()));
            tireSet = db.getTireSetProvider().saveRecord(tireSet);
            assertEquals(List.of(maintenance.getId()),
                    db.getTireSetProvider().getRecordById(tireSet.getId()).orElseThrow().getMaintenanceRecordIds());

            TireUsageRecord usage = new TireUsageRecord();
            usage.setSessionType(SessionType.RACE);
            usage.setUsageDate(LocalDate.of(2026, 12, 29));
            usage.setStintOrder(1);
            usage.setLapsCompleted(25);
            usage.setDistanceKm(105.0);
            usage.setWearBeforePercent(10.0);
            usage.setWearAfterPercent(42.0);
            usage.setHeatCyclesAdded(3);
            usage.setAvgTrackTempC(31.5);
            usage.setTireSetId(tireSet.getId());
            usage.setRaceEntryId(entry.getId());
            usage = db.getTireUsageRecordProvider().saveRecord(usage);

            LogisticsTransport transport = new LogisticsTransport();
            transport.setTransportType(TransportType.CAR_TRANSPORTER_TRUCK);
            transport.setDepartureLocation("Rostov-on-Don");
            transport.setDestinationLocation("Moscow");
            transport.setDepartureDate(LocalDate.of(2026, 12, 27));
            transport.setArrivalDate(LocalDate.of(2026, 12, 28));
            transport.setCargoDescription("Cars and tires");
            transport.setPassengersCount(10);
            transport.setStatus(DeliveryStatus.PLANNED);
            transport.setTeamId(team.getId());
            transport.setRaceId(race.getId());
            transport = db.getLogisticsTransportProvider().saveRecord(transport);

            assertEquals(3, db.getTeamMemberProvider().getAllRecords().size());
            assertEquals(1, db.getCarProvider().getAllRecords().size());
            assertEquals(1, db.getCarSetupProvider().getAllRecords().size());
            assertEquals(1, db.getMaintenanceRecordProvider().getAllRecords().size());
            assertEquals(1, db.getTireSetProvider().getAllRecords().size());
            assertEquals(1, db.getTireUsageRecordProvider().getAllRecords().size());
            assertEquals(1, db.getRaceProvider().getAllRecords().size());
            assertEquals(1, db.getRaceEntryProvider().getAllRecords().size());
            assertEquals(1, db.getFinancialTransactionProvider().getAllRecords().size());
            assertEquals(1, db.getSupplierProvider().getAllRecords().size());
            assertEquals(1, db.getSupplyOrderProvider().getAllRecords().size());
            assertEquals(1, db.getLogisticsTransportProvider().getAllRecords().size());

            // UPDATE
            team.setName("Renamed Team");
            db.getTeamProvider().updateRecord(team);
            assertEquals("Renamed Team", db.getTeamProvider().getRecordById(team.getId()).orElseThrow().getName());
            assertNotNull(transaction.getId());
            assertNotNull(usage.getId());
            assertNotNull(transport.getId());

            // DELETE
            assertTrue(db.getLogisticsTransportProvider().deleteRecord(transport.getId()));
            assertFalse(db.getLogisticsTransportProvider().deleteRecord(transport.getId()));
            assertTrue(db.getLogisticsTransportProvider().getRecordById(transport.getId()).isEmpty());
        }
    }

    @Test
    void foreignKeysUniqueIndexesAndMissingRecordsAreHandled(@TempDir Path tempDir) {
        try (AutosportDatabase db = new AutosportDatabase(fileUrl(tempDir))) {
            Team team = db.getTeamProvider().saveRecord(team("Constraint Team"));
            Car car = db.getCarProvider().saveRecord(car(team.getId(), "CAR-UNIQUE-1"));
            Driver driver = (Driver) db.getTeamMemberProvider()
                    .saveRecord(driver(team.getId(), "constraint@test.example"));

            // Missing parent team violates foreign key
            assertThrows(DatabaseIntegrityException.class,
                    () -> db.getTeamMemberProvider().saveRecord(driver(99_999L, "orphan@test.example")));
            assertThrows(DatabaseIntegrityException.class,
                    () -> db.getCarProvider().saveRecord(car(99_999L, "CAR-ORPHAN")));

            // Duplicate unique chassis number
            assertThrows(DatabaseIntegrityException.class,
                    () -> db.getCarProvider().saveRecord(car(team.getId(), "CAR-UNIQUE-1")));

            // Missing parent in child table
            RaceEntry entry = new RaceEntry();
            entry.setRegistrationDate(LocalDateTime.of(2026, 12, 25, 10, 0));
            entry.setRaceId(99_999L);
            entry.setDriverId(driver.getId());
            entry.setCarId(car.getId());
            assertThrows(DatabaseIntegrityException.class, () -> db.getRaceEntryProvider().saveRecord(entry));

            // Duplicate order number
            Supplier supplier = new Supplier();
            supplier.setCompanyName("Supplier");
            supplier.setSupplyCategory(SupplyCategory.ENGINE_PARTS);
            supplier = db.getSupplierProvider().saveRecord(supplier);
            Supplier finalSupplier = supplier;
            SupplyOrder order = new SupplyOrder();
            order.setOrderNumber("ORD-UNIQUE");
            order.setCategory(SupplyCategory.ENGINE_PARTS);
            order.setOrderDate(LocalDate.of(2026, 12, 1));
            order.setExpectedDeliveryDate(LocalDate.of(2026, 12, 5));
            order.setQuantity(1);
            order.setUnitPrice(100.0);
            order.setTeamId(team.getId());
            order.setSupplierId(supplier.getId());
            db.getSupplyOrderProvider().saveRecord(order);

            SupplyOrder duplicate = new SupplyOrder();
            duplicate.setOrderNumber("ORD-UNIQUE");
            duplicate.setCategory(SupplyCategory.ENGINE_PARTS);
            duplicate.setOrderDate(LocalDate.of(2026, 12, 1));
            duplicate.setExpectedDeliveryDate(LocalDate.of(2026, 12, 5));
            duplicate.setQuantity(1);
            duplicate.setUnitPrice(100.0);
            duplicate.setTeamId(team.getId());
            duplicate.setSupplierId(finalSupplier.getId());
            assertThrows(DatabaseIntegrityException.class, () -> db.getSupplyOrderProvider().saveRecord(duplicate));

            // Missing row errors
            Team missing = team("Missing");
            missing.setId(123_456L);
            assertThrows(EntityNotFoundException.class, () -> db.getTeamProvider().updateRecord(missing));
            assertFalse(db.getTeamProvider().deleteRecord(123_456L));

            // Cascade delete team_members, SET NULL on cars
            assertTrue(db.getTeamProvider().deleteRecord(team.getId()));
            assertTrue(db.getTeamMemberProvider().getRecordById(driver.getId()).isEmpty());
            Car remainingCar = db.getCarProvider().getRecordById(car.getId()).orElseThrow();
            assertNull(remainingCar.getTeamId());
        }
    }

    @Test
    void fileDatabasePersistsDataAcrossReopen(@TempDir Path tempDir) throws Exception {
        String url = fileUrl(tempDir);
        Long teamId;
        try (AutosportDatabase db = new AutosportDatabase(url)) {
            Team team = db.getTeamProvider().saveRecord(team("Persistent Team"));
            teamId = team.getId();
            assertEquals(0, db.getCarProvider().getAllRecords().size());
        }
        Path dbFile = tempDir.resolve("h2db.mv.db");
        assertTrue(Files.exists(dbFile), "H2 file database must be created on disk");

        try (AutosportDatabase reopened = new AutosportDatabase(url)) {
            assertEquals("Persistent Team", reopened.getTeamProvider().getRecordById(teamId).orElseThrow().getName());
            assertEquals(1, reopened.getTeamProvider().getAllRecords().size());
        }
    }

    @Test
    void serviceOperationsArePersistedAndRestoredFromH2(@TempDir Path tempDir) throws Exception {
        String url = fileUrl(tempDir);
        Long teamId;
        Long driverId;
        Long carId;
        Long raceId;
        Long supplierId;
        Long orderId;
        Long tireSetId;
        Long entryId;
        try (AutosportDatabase db = new AutosportDatabase(url)) {
            AutosportService service = new AutosportService(null, db);
            LocalDate today = LocalDate.of(2026, 12, 29);

            Team team = new Team();
            team.setName("Service Team");
            team.setBaseLocation("Rostov-on-Don");
            team.setFoundedYear(2010);
            team.setChampionshipCategory("Touring");
            team.setBaseCurrency("RUB");
            team.setSeasonBudgetLimit(10_000_000.0);
            service.createTeam(team);
            teamId = team.getId();

            Engineer engineer = engineer(teamId, "service-eng@test.example");
            service.registerTeamMember(teamId, engineer);
            service.assignEngineerSpecialization(engineer.getId(), "Tires", "FIA A", true);
            Mechanic mechanic = mechanic(teamId, "service-mec@test.example");
            service.registerTeamMember(teamId, mechanic);
            Driver driver = driver(teamId, "service-drv@test.example");
            service.registerTeamMember(teamId, driver);
            driverId = driver.getId();

            Car car = new Car();
            car.setChassisNumber("SERVICE-CAR-1");
            car.setModel("F1");
            car.setManufacturer("Autosport");
            car.setEngineModel("V6");
            car.setHorsePower(750);
            car.setWeightKg(798.0);
            car.setMileageKm(100.0);
            car.setRole(CarRole.RACE_CAR);
            service.addCar(teamId, car);
            carId = car.getId();

            CarSetup setup = new CarSetup();
            setup.setVersionTag("base");
            setup.setTrackType("fast");
            setup.setTireCompound(TireCompound.SOFT);
            setup.setFrontTirePressurePsi(22.5);
            setup.setRearTirePressurePsi(21.0);
            setup.setFrontCamberDeg(-2.0);
            setup.setRearCamberDeg(-1.5);
            setup.setFrontWingAngle(70.0);
            setup.setRearWingAngle(75.0);
            setup.setRideHeightMm(60.0);
            setup.setCreatedAt(LocalDateTime.of(2026, 12, 29, 12, 0));
            service.changeCarConfiguration(carId, engineer.getId(), setup);

            Race race = race("Service Grand Prix");
            service.createRace(race);
            raceId = race.getId();
            RaceEntry entry = service.enterRace(raceId, driverId, carId);
            entryId = entry.getId();
            service.recordRaceResult(raceId, entryId, 1, "1:30.000", 1, true, null);

            Supplier supplier = new Supplier();
            supplier.setCompanyName("Service Supplier");
            supplier.setSupplyCategory(SupplyCategory.TIRES);
            service.addSupplier(supplier);
            supplierId = supplier.getId();

            SupplyOrder order = new SupplyOrder();
            order.setOrderNumber("SERVICE-ORD-1");
            order.setCategory(SupplyCategory.TIRES);
            order.setOrderDate(today.minusDays(10));
            order.setExpectedDeliveryDate(today.minusDays(2));
            order.setQuantity(1);
            order.setUnitPrice(1000.0);
            service.createSupplyOrder(teamId, supplierId, order);
            orderId = order.getId();

            FinancialTransaction transaction = new FinancialTransaction();
            transaction.setTransactionDate(today);
            transaction.setType(TransactionType.INCOME);
            transaction.setCategory(FinanceCategory.SPONSORSHIP);
            transaction.setAmount(5000.0);
            service.addFinancialTransaction(teamId, transaction);

            TireSet tireSet = new TireSet();
            tireSet.setSetCode("SERVICE-TS-1");
            tireSet.setCompound(TireCompound.SOFT);
            tireSet.setReceivedDate(today);
            tireSet.setTreadDepthMm(7.0);
            service.addTireSet(orderId, tireSet);
            tireSetId = tireSet.getId();
            service.assignTireSetToCar(tireSetId, carId);
            TireUsageRecord usage = new TireUsageRecord();
            usage.setSessionType(SessionType.RACE);
            usage.setUsageDate(today);
            usage.setStintOrder(1);
            usage.setLapsCompleted(10);
            usage.setDistanceKm(40.0);
            usage.setWearBeforePercent(0.0);
            usage.setWearAfterPercent(15.0);
            usage.setHeatCyclesAdded(1);
            service.recordTireUsage(tireSetId, entryId, usage);

            MaintenanceRecord planned = service.planMaintenance(carId, "Inspection", today.minusDays(3), "Check");
            service.performMaintenance(planned.getId(), mechanic.getId(), today.minusDays(2),
                    "Done", true, 2.0, 3000.0);

            LogisticsTransport transport = new LogisticsTransport();
            transport.setTransportType(TransportType.CAR_TRANSPORTER_TRUCK);
            transport.setDepartureLocation("Rostov");
            transport.setDestinationLocation("Moscow");
            transport.setDepartureDate(today);
            service.addLogisticsTransport(teamId, raceId, transport);

            assertEquals(1, db.getTeamProvider().getAllRecords().size());
            assertEquals(3, db.getTeamMemberProvider().getAllRecords().size());
            assertEquals(1, db.getCarProvider().getAllRecords().size());
            assertEquals(1, db.getCarSetupProvider().getAllRecords().size());
            assertEquals(1, db.getMaintenanceRecordProvider().getAllRecords().size());
            assertEquals(1, db.getTireSetProvider().getAllRecords().size());
            assertEquals(1, db.getTireUsageRecordProvider().getAllRecords().size());
            assertEquals(1, db.getRaceProvider().getAllRecords().size());
            assertEquals(1, db.getRaceEntryProvider().getAllRecords().size());
            assertEquals(2, db.getFinancialTransactionProvider().getAllRecords().size());
            assertEquals(1, db.getSupplierProvider().getAllRecords().size());
            assertEquals(1, db.getSupplyOrderProvider().getAllRecords().size());
            assertEquals(1, db.getLogisticsTransportProvider().getAllRecords().size());
        }

        try (AutosportDatabase reopened = new AutosportDatabase(url)) {
            AutosportService restored = new AutosportService(null, reopened);
            assertEquals("Service Team", restored.getTeamById(teamId).orElseThrow().getName());
            assertEquals(1, restored.getCarSetups(carId).size());
            assertEquals(1, restored.getRaceEntries(raceId).size());
            assertEquals(1, restored.getAllSupplyOrders().size());
            assertEquals(1, restored.getAllTireSets().size());
            assertEquals(1, restored.getAllLogisticsTransports().size());
            assertTrue((restored.getMemberById(driverId).orElseThrow() instanceof Driver));
            assertTrue(restored.getCarById(carId).isPresent());
            assertTrue(restored.getTireSetById(tireSetId).isPresent());
            assertEquals("Service Supplier", restored.getAllSuppliers().get(0).getCompanyName());
        }
    }
}
