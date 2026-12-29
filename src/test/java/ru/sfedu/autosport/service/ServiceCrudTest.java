package ru.sfedu.autosport.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.sfedu.autosport.model.finance.FinanceCategory;
import ru.sfedu.autosport.model.finance.FinancialTransaction;
import ru.sfedu.autosport.model.finance.TransactionType;
import ru.sfedu.autosport.model.fleet.Car;
import ru.sfedu.autosport.model.fleet.CarRole;
import ru.sfedu.autosport.model.fleet.CarSetup;
import ru.sfedu.autosport.model.fleet.MaintenanceRecord;
import ru.sfedu.autosport.model.fleet.SessionType;
import ru.sfedu.autosport.model.fleet.TireCompound;
import ru.sfedu.autosport.model.fleet.TireSet;
import ru.sfedu.autosport.model.fleet.TireUsageRecord;
import ru.sfedu.autosport.model.logistics.DeliveryStatus;
import ru.sfedu.autosport.model.logistics.LogisticsTransport;
import ru.sfedu.autosport.model.logistics.Supplier;
import ru.sfedu.autosport.model.logistics.SupplyCategory;
import ru.sfedu.autosport.model.logistics.SupplyOrder;
import ru.sfedu.autosport.model.logistics.TransportType;
import ru.sfedu.autosport.model.racing.Race;
import ru.sfedu.autosport.model.racing.RaceEntry;
import ru.sfedu.autosport.model.team.AdminStaff;
import ru.sfedu.autosport.model.team.Coach;
import ru.sfedu.autosport.model.team.Driver;
import ru.sfedu.autosport.model.team.Engineer;
import ru.sfedu.autosport.model.team.Mechanic;
import ru.sfedu.autosport.model.team.MedicalStaff;
import ru.sfedu.autosport.model.team.Team;
import ru.sfedu.autosport.model.team.TeamMember;
import ru.sfedu.autosport.provider.jdbc.AutosportDatabase;

/**
 * Tests full service-level CRUD operations, cascading deletes and persistence
 * of updates/deletes in the H2 database.
 */
@Tag("crud")
class ServiceCrudTest {

    private static String fileUrl(Path dir) {
        return "jdbc:h2:file:" + dir.resolve("h2db").toAbsolutePath().toString().replace('\\', '/');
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

    private Driver createDriver(AutosportService service, long teamId, String email) {
        Driver driver = new Driver();
        fillBaseMember(driver, email);
        driver.setLicenseNumber("FIA-RU-2026-044");
        driver.setLicenseExpiryDate(LocalDate.now().plusYears(2));
        driver.setRacingNumber(44);
        driver.setWeightKg(68.5);
        driver.setPreferredTireCompound(TireCompound.SOFT);
        driver.setMedicalCleared(true);
        return service.registerTeamMember(teamId, driver);
    }

    private Engineer createEngineer(AutosportService service, long teamId, String email) {
        Engineer engineer = new Engineer();
        fillBaseMember(engineer, email);
        engineer.setSpecialization("Chassis");
        engineer.setCertificationLevel("FIA Grade A");
        engineer.setTireSpecialist(true);
        return service.registerTeamMember(teamId, engineer);
    }

    private Mechanic createMechanic(AutosportService service, long teamId, String email) {
        Mechanic mechanic = new Mechanic();
        fillBaseMember(mechanic, email);
        mechanic.setPitStopRole("Wheel gun");
        mechanic.setAssignedGarageBay(2);
        mechanic.setToolCertification("Safety");
        return service.registerTeamMember(teamId, mechanic);
    }

    private void fillBaseMember(TeamMember member, String email) {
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

    private Car createCar(AutosportService service, long teamId, String chassis) {
        Car car = new Car();
        car.setChassisNumber(chassis);
        car.setModel("Formula Touring F1");
        car.setManufacturer("Autosport Engineering");
        car.setEngineModel("V6 Turbo Hybrid");
        car.setHorsePower(750);
        car.setWeightKg(798.0);
        car.setMileageKm(100.0);
        car.setRole(CarRole.RACE_CAR);
        return service.addCar(teamId, car);
    }

    private Race createRace(AutosportService service, int round) {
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
        return service.createRace(race);
    }

    private FinancialTransaction transaction(double amount, TransactionType type) {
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

    @Test
    void fullCrudUpdatesAndDeletesArePersistedInH2(@TempDir Path tempDir) {
        String url = fileUrl(tempDir);
        long teamId;
        long carId;
        long raceId;
        long supplierId;
        long orderId;
        long tireSetId;
        long transactionId;
        long transportId;
        try (AutosportDatabase db = new AutosportDatabase(url)) {
            AutosportService service = new AutosportService(null, db);
            Team team = service.createTeam(team("Crud Team"));
            teamId = team.getId();

            Team updatedTeam = team("Crud Team Updated");
            updatedTeam.setBaseLocation("Moscow");
            updatedTeam.setSeasonBudgetLimit(8_000_000.0);
            service.updateTeam(teamId, updatedTeam);
            assertEquals("Crud Team Updated", service.getTeamById(teamId).orElseThrow().getName());
            assertEquals("Crud Team Updated",
                    db.getTeamProvider().getRecordById(teamId).orElseThrow().getName());

            Engineer engineer = createEngineer(service, teamId, "eng.crud@example.com");
            Mechanic mechanic = createMechanic(service, teamId, "mec.crud@example.com");
            Driver driver = createDriver(service, teamId, "drv.crud@example.com");

            Car car = createCar(service, teamId, "CRUD-CHASSIS-1");
            carId = car.getId();
            Car updatedCar = new Car();
            updatedCar.setChassisNumber("CRUD-CHASSIS-1");
            updatedCar.setModel("Formula Touring F2");
            updatedCar.setManufacturer("Autosport Engineering");
            updatedCar.setEngineModel("V6 Turbo");
            updatedCar.setHorsePower(780);
            updatedCar.setWeightKg(790.0);
            updatedCar.setMileageKm(250.0);
            updatedCar.setRole(CarRole.TEST_CAR);
            updatedCar.setStatus(car.getStatus());
            updatedCar.setTeamId(teamId);
            service.updateCar(carId, updatedCar);
            assertEquals("Formula Touring F2", service.getCarById(carId).orElseThrow().getModel());
            assertEquals("Formula Touring F2",
                    db.getCarProvider().getRecordById(carId).orElseThrow().getModel());

            CarSetup setup = new CarSetup();
            setup.setTrackType("fast");
            setup.setTireCompound(TireCompound.SOFT);
            setup.setFrontTirePressurePsi(22.5);
            setup.setRearTirePressurePsi(21.0);
            setup.setRideHeightMm(70.0);
            setup = service.changeCarConfiguration(carId, engineer.getId(), setup);
            CarSetup updatedSetup = new CarSetup();
            updatedSetup.setVersionTag("updated");
            updatedSetup.setTrackType("slow");
            updatedSetup.setTireCompound(TireCompound.WET);
            updatedSetup.setFrontTirePressurePsi(23.0);
            updatedSetup.setRearTirePressurePsi(22.0);
            updatedSetup.setRideHeightMm(60.0);
            updatedSetup.setEngineerId(engineer.getId());
            service.updateCarSetup(setup.getId(), updatedSetup);
            assertEquals("updated", service.getCarSetupById(setup.getId()).orElseThrow().getVersionTag());
            assertEquals("updated",
                    db.getCarSetupProvider().getRecordById(setup.getId()).orElseThrow().getVersionTag());
            assertTrue(service.deleteCarSetup(setup.getId()));
            assertTrue(service.getCarSetupById(setup.getId()).isEmpty());

            MaintenanceRecord maintenance = service.planMaintenance(carId, "Inspection",
                    LocalDate.now().plusDays(1), "Initial");
            service.updateMaintenanceRecord(maintenance.getId(), "Brake service",
                    LocalDate.now().plusDays(2), "Updated work");
            assertEquals("Brake service", service.getMaintenanceRecordById(maintenance.getId())
                    .orElseThrow().getMaintenanceType());
            assertTrue(service.deleteMaintenanceRecord(maintenance.getId()));
            assertTrue(db.getMaintenanceRecordProvider().getRecordById(maintenance.getId()).isEmpty());

            Race race = createRace(service, 1);
            raceId = race.getId();
            Race updatedRace = new Race();
            updatedRace.setChampionshipName("Autosport Touring Championship");
            updatedRace.setRoundNumber(1);
            updatedRace.setName("Rostov Grand Prix Updated");
            updatedRace.setCountry("Russia");
            updatedRace.setTrackLocation("Rostov Raceway");
            updatedRace.setTrackLengthKm(4.2);
            updatedRace.setLapsCount(55);
            updatedRace.setRaceDate(race.getRaceDate());
            updatedRace.setTrackTempC(30.0);
            updatedRace.setMandatoryPitStops(2);
            service.updateRace(raceId, updatedRace);
            assertEquals("Rostov Grand Prix Updated",
                    service.getRaceById(raceId).orElseThrow().getName());

            RaceEntry entry = service.enterRace(raceId, driver.getId(), carId);
            service.updateRaceEntry(entry.getId(), 3, "1:30.000", 2);
            assertEquals(3, service.getRaceEntryById(entry.getId()).orElseThrow().getGridPosition());
            service.recordRaceResult(raceId, entry.getId(), 1, "1:29.500", 1, true, null);
            assertEquals(25, service.getMemberById(driver.getId()).orElseThrow() instanceof Driver d
                    ? d.getTotalPoints() : -1);
            assertTrue(service.deleteRaceEntry(entry.getId()));
            Driver driverAfterDelete = (Driver) service.getMemberById(driver.getId()).orElseThrow();
            assertEquals(0, driverAfterDelete.getTotalPoints());
            assertEquals(0, driverAfterDelete.getWinsCount());
            assertEquals(0, ((Driver) db.getTeamMemberProvider().getRecordById(driver.getId())
                    .orElseThrow()).getTotalPoints());

            FinancialTransaction tx = service.addFinancialTransaction(teamId,
                    transaction(1000.0, TransactionType.INCOME));
            transactionId = tx.getId();
            assertEquals(1000.0, service.getTeamBalance(teamId));
            FinancialTransaction updatedTx = transaction(300.0, TransactionType.INCOME);
            updatedTx.setDescription("Updated income");
            service.updateFinancialTransaction(transactionId, updatedTx);
            assertEquals(300.0, service.getTeamBalance(teamId));
            assertEquals(300.0, db.getTeamProvider().getRecordById(teamId).orElseThrow().getCurrentBalance());
            assertTrue(service.deleteFinancialTransaction(transactionId));
            assertEquals(0.0, service.getTeamBalance(teamId));
            assertEquals(0.0, db.getTeamProvider().getRecordById(teamId).orElseThrow().getCurrentBalance());

            Supplier supplier = new Supplier();
            supplier.setCompanyName("Crud Supplier");
            supplier.setSupplyCategory(SupplyCategory.TIRES);
            supplier = service.addSupplier(supplier);
            supplierId = supplier.getId();
            Supplier updatedSupplier = new Supplier();
            updatedSupplier.setCompanyName("Crud Supplier Updated");
            updatedSupplier.setSupplyCategory(SupplyCategory.ENGINE_PARTS);
            service.updateSupplier(supplierId, updatedSupplier);
            assertEquals("Crud Supplier Updated",
                    service.getSupplierById(supplierId).orElseThrow().getCompanyName());

            SupplyOrder order = new SupplyOrder();
            order.setOrderNumber("CRUD-ORD-1");
            order.setCategory(SupplyCategory.TIRES);
            order.setOrderDate(LocalDate.now());
            order.setExpectedDeliveryDate(LocalDate.now().plusDays(5));
            order.setItemDescription("Tires");
            order.setQuantity(2);
            order.setUnitPrice(1000.0);
            order = service.createSupplyOrder(teamId, supplierId, order);
            orderId = order.getId();
            SupplyOrder updatedOrder = new SupplyOrder();
            updatedOrder.setOrderNumber("CRUD-ORD-1");
            updatedOrder.setCategory(SupplyCategory.TIRES);
            updatedOrder.setOrderDate(LocalDate.now());
            updatedOrder.setExpectedDeliveryDate(LocalDate.now().plusDays(6));
            updatedOrder.setItemDescription("Tires updated");
            updatedOrder.setQuantity(3);
            updatedOrder.setUnitPrice(1200.0);
            updatedOrder.setStatus(DeliveryStatus.IN_TRANSIT);
            service.updateSupplyOrder(orderId, updatedOrder);
            assertEquals(3, service.getSupplyOrderById(orderId).orElseThrow().getQuantity());

            LogisticsTransport transport = new LogisticsTransport();
            transport.setTransportType(TransportType.CAR_TRANSPORTER_TRUCK);
            transport.setDepartureLocation("Rostov-on-Don");
            transport.setDestinationLocation("Moscow");
            transport.setDepartureDate(LocalDate.now());
            transport.setArrivalDate(LocalDate.now().plusDays(1));
            transport.setPassengersCount(5);
            transport = service.addLogisticsTransport(teamId, raceId, transport);
            transportId = transport.getId();
            LogisticsTransport updatedTransport = new LogisticsTransport();
            updatedTransport.setTransportType(TransportType.TEAM_BUS);
            updatedTransport.setDepartureLocation("Moscow");
            updatedTransport.setDestinationLocation("Sochi");
            updatedTransport.setDepartureDate(LocalDate.now().plusDays(2));
            updatedTransport.setArrivalDate(LocalDate.now().plusDays(3));
            updatedTransport.setPassengersCount(8);
            updatedTransport.setStatus(DeliveryStatus.IN_TRANSIT);
            service.updateLogisticsTransport(transportId, updatedTransport);
            assertEquals(TransportType.TEAM_BUS,
                    service.getLogisticsTransportById(transportId).orElseThrow().getTransportType());

            TireSet tireSet = new TireSet();
            tireSet.setSetCode("CRUD-TS-1");
            tireSet.setCompound(TireCompound.SOFT);
            tireSet.setReceivedDate(LocalDate.now());
            tireSet.setTreadDepthMm(7.0);
            tireSet = service.addTireSet(orderId, tireSet);
            tireSetId = tireSet.getId();
            service.assignTireSetToCar(tireSetId, carId);

            TireUsageRecord usage = new TireUsageRecord();
            usage.setSessionType(SessionType.RACE);
            usage.setUsageDate(LocalDate.now());
            usage.setStintOrder(1);
            usage.setLapsCompleted(10);
            usage.setDistanceKm(42.0);
            usage.setWearBeforePercent(0.0);
            usage.setWearAfterPercent(20.0);
            usage.setHeatCyclesAdded(2);
            usage = service.recordTireUsage(tireSetId, null, usage);
            TireUsageRecord updatedUsage = new TireUsageRecord();
            updatedUsage.setSessionType(SessionType.QUALIFYING);
            updatedUsage.setUsageDate(LocalDate.now());
            updatedUsage.setStintOrder(1);
            updatedUsage.setLapsCompleted(5);
            updatedUsage.setDistanceKm(21.0);
            updatedUsage.setWearBeforePercent(0.0);
            updatedUsage.setWearAfterPercent(30.0);
            updatedUsage.setHeatCyclesAdded(1);
            service.updateTireUsage(usage.getId(), updatedUsage);
            assertEquals(30.0, service.getTireSetById(tireSetId).orElseThrow().getWearPercent());
            assertEquals(21.0, service.getTireSetById(tireSetId).orElseThrow().getTotalMileageKm());
            assertTrue(service.deleteTireUsage(usage.getId()));
            assertEquals(0.0, service.getTireSetById(tireSetId).orElseThrow().getWearPercent());

            TireSet updatedTireSet = new TireSet();
            updatedTireSet.setSetCode("CRUD-TS-1");
            updatedTireSet.setCompound(TireCompound.MEDIUM);
            updatedTireSet.setReceivedDate(LocalDate.now());
            updatedTireSet.setTreadDepthMm(6.5);
            updatedTireSet.setCarId(carId);
            service.updateTireSet(tireSetId, updatedTireSet);
            assertEquals(TireCompound.MEDIUM,
                    service.getTireSetById(tireSetId).orElseThrow().getCompound());
        }

        try (AutosportDatabase db = new AutosportDatabase(url)) {
            AutosportService restored = new AutosportService(null, db);
            assertEquals("Crud Team Updated", restored.getTeamById(teamId).orElseThrow().getName());
            assertEquals(0.0, restored.getTeamBalance(teamId));
            assertEquals("Formula Touring F2", restored.getCarById(carId).orElseThrow().getModel());
            assertEquals("Rostov Grand Prix Updated", restored.getRaceById(raceId).orElseThrow().getName());
            assertEquals(TireCompound.MEDIUM, restored.getTireSetById(tireSetId).orElseThrow().getCompound());
            assertEquals("Crud Supplier Updated",
                    restored.getSupplierById(supplierId).orElseThrow().getCompanyName());
            assertEquals(3, restored.getSupplyOrderById(orderId).orElseThrow().getQuantity());
            assertEquals(TransportType.TEAM_BUS,
                    restored.getLogisticsTransportById(transportId).orElseThrow().getTransportType());

            assertTrue(restored.deleteTireSet(tireSetId));
            assertTrue(db.getTireSetProvider().getRecordById(tireSetId).isEmpty());
            assertTrue(restored.deleteSupplyOrder(orderId));
            assertTrue(restored.getSupplyOrderById(orderId).isEmpty());
            assertTrue(restored.deleteLogisticsTransport(transportId));
            assertTrue(restored.deleteSupplier(supplierId));
            assertTrue(restored.getSupplierById(supplierId).isEmpty());

            assertTrue(restored.deleteCar(carId));
            assertTrue(restored.getAllCars().isEmpty());
            assertTrue(db.getCarProvider().getAllRecords().isEmpty());
            assertTrue(db.getCarSetupProvider().getAllRecords().isEmpty());
            assertTrue(db.getMaintenanceRecordProvider().getAllRecords().isEmpty());

            assertTrue(restored.deleteRace(raceId));
            assertTrue(restored.getAllRaces().isEmpty());
            assertTrue(restored.deleteTeam(teamId));
            assertFalse(restored.getTeamById(teamId).isPresent());
            assertTrue(db.getTeamProvider().getAllRecords().isEmpty());
            assertTrue(db.getTeamMemberProvider().getAllRecords().isEmpty());
        }
    }

    @Test
    void additionalMemberSubtypesSupportCrud() {
        AutosportService service = new AutosportService();
        Team team = service.createTeam(team("Subtype Team"));

        AdminStaff admin = new AdminStaff();
        fillBaseMember(admin, "admin@example.com");
        admin.setDepartment("Logistics");
        admin.setPositionTitle("Team Manager");
        admin.setAccessLevel("FULL");
        admin = service.registerTeamMember(team.getId(), admin);

        Coach coach = new Coach();
        fillBaseMember(coach, "coach@example.com");
        coach.setTrainingFocus("Racecraft");
        coach.setCoachingLicense("FIA Coach");
        coach = service.registerTeamMember(team.getId(), coach);

        MedicalStaff medic = new MedicalStaff();
        fillBaseMember(medic, "medic@example.com");
        medic.setMedicalSpecialty("Trauma");
        medic.setMedicalLicenseId("MED-1");
        medic.setEmergencyCertified(true);
        medic = service.registerTeamMember(team.getId(), medic);

        AdminStaff updatedAdmin = new AdminStaff();
        fillBaseMember(updatedAdmin, "admin@example.com");
        updatedAdmin.setDepartment("Finance");
        updatedAdmin.setPositionTitle("Finance Director");
        updatedAdmin.setAccessLevel("READ");
        service.updateTeamMember(admin.getId(), updatedAdmin);
        assertEquals("Finance", ((AdminStaff) service.getMemberById(admin.getId())
                .orElseThrow()).getDepartment());

        Coach updatedCoach = new Coach();
        fillBaseMember(updatedCoach, "coach@example.com");
        updatedCoach.setTrainingFocus("Strategy");
        updatedCoach.setCoachingLicense("FIA Coach 2");
        service.updateTeamMember(coach.getId(), updatedCoach);
        assertEquals("Strategy", ((Coach) service.getMemberById(coach.getId())
                .orElseThrow()).getTrainingFocus());

        MedicalStaff updatedMedic = new MedicalStaff();
        fillBaseMember(updatedMedic, "medic@example.com");
        updatedMedic.setMedicalSpecialty("Emergency");
        updatedMedic.setMedicalLicenseId("MED-2");
        updatedMedic.setEmergencyCertified(true);
        service.updateTeamMember(medic.getId(), updatedMedic);
        assertEquals("Emergency", ((MedicalStaff) service.getMemberById(medic.getId())
                .orElseThrow()).getMedicalSpecialty());

        assertTrue(service.removeTeamMember(admin.getId()));
        assertTrue(service.removeTeamMember(coach.getId()));
        assertTrue(service.removeTeamMember(medic.getId()));
        assertTrue(service.getAllMembers().isEmpty());
    }
}
