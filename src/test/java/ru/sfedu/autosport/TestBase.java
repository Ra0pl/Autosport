package ru.sfedu.autosport;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ru.sfedu.autosport.model.finance.FinanceCategory;
import ru.sfedu.autosport.model.finance.FinancialTransaction;
import ru.sfedu.autosport.model.finance.TransactionType;
import ru.sfedu.autosport.model.fleet.Car;
import ru.sfedu.autosport.model.fleet.CarRole;
import ru.sfedu.autosport.model.fleet.CarSetup;
import ru.sfedu.autosport.model.fleet.CarStatus;
import ru.sfedu.autosport.model.fleet.TireCompound;
import ru.sfedu.autosport.model.team.Driver;
import ru.sfedu.autosport.model.team.Team;

/**
 * Shared factory methods for test entities, inherited by data provider tests.
 */
public class TestBase {

    protected Team createTeam() {
        Team team = new Team();
        team.setName("Autosport Test Team");
        team.setBaseLocation("Rostov-on-Don");
        team.setFoundedYear(2010);
        team.setChampionshipCategory("Touring");
        team.setBaseCurrency("RUB");
        team.setSeasonBudgetLimit(10_000_000.0);
        team.setCurrentBalance(500_000.0);
        return team;
    }

    protected Car createCar() {
        Car car = new Car();
        car.setChassisNumber("AUT-TEST-001");
        car.setModel("Formula Touring F1");
        car.setManufacturer("Autosport Engineering");
        car.setEngineModel("V6 Turbo Hybrid");
        car.setHorsePower(750);
        car.setWeightKg(798.0);
        car.setMileageKm(1200.5);
        car.setRole(CarRole.RACE_CAR);
        car.setStatus(CarStatus.READY);
        car.setTeamId(1L);
        return car;
    }

    protected CarSetup createCarSetup() {
        CarSetup setup = new CarSetup();
        setup.setVersionTag("monza-low-downforce");
        setup.setTrackType("Monza, \"high speed\" & <low downforce>\nline 2");
        setup.setTireCompound(TireCompound.SOFT);
        setup.setFrontTirePressurePsi(22.5);
        setup.setRearTirePressurePsi(21.0);
        setup.setFrontCamberDeg(-2.5);
        setup.setRearCamberDeg(-1.8);
        setup.setFrontWingAngle(75.0);
        setup.setRearWingAngle(80.0);
        setup.setRideHeightMm(60.0);
        setup.setCreatedAt(LocalDateTime.of(2026, 12, 29, 12, 34, 56, 123_000_000));
        setup.setCarId(1L);
        setup.setEngineerId(2L);
        return setup;
    }

    protected FinancialTransaction createFinancialTransaction() {
        FinancialTransaction transaction = new FinancialTransaction();
        transaction.setTransactionDate(LocalDate.of(2026, 12, 20));
        transaction.setType(TransactionType.EXPENSE);
        transaction.setCategory(FinanceCategory.MAINTENANCE);
        transaction.setAmount(45_000.0);
        transaction.setCurrency("RUB");
        transaction.setInvoiceNumber("INV-001");
        transaction.setDescription("Brake pads, \"front\" & <rear>; note\nsecond line");
        transaction.setTeamId(1L);
        transaction.setSupplyOrderId(null);
        return transaction;
    }

    protected Driver createDriver() {
        Driver driver = new Driver();
        driver.setFirstName("Alexey");
        driver.setLastName("Smirnov");
        driver.setMiddleName("Dmitrievich");
        driver.setBirthDate(LocalDate.of(2000, 5, 15));
        driver.setNationality("RU");
        driver.setPhone("+7-900-100-01-03");
        driver.setEmail("alexey.smirnov@autosport.example");
        driver.setHireDate(LocalDate.of(2023, 1, 10));
        driver.setExperienceYears(6);
        driver.setSalary(250_000.0);
        driver.setActive(true);
        driver.setTeamId(1L);
        driver.setLicenseNumber("FIA-RU-2026-044");
        driver.setLicenseExpiryDate(LocalDate.of(2028, 12, 31));
        driver.setRacingNumber(44);
        driver.setWeightKg(68.5);
        driver.setPreferredTireCompound(TireCompound.SOFT);
        driver.setMedicalCleared(true);
        return driver;
    }

    protected List<Class<?>> concreteEntityClasses() {
        return List.of(
                Team.class,
                Driver.class,
                ru.sfedu.autosport.model.team.Engineer.class,
                ru.sfedu.autosport.model.team.Mechanic.class,
                ru.sfedu.autosport.model.team.Coach.class,
                ru.sfedu.autosport.model.team.MedicalStaff.class,
                ru.sfedu.autosport.model.team.AdminStaff.class,
                FinancialTransaction.class,
                ru.sfedu.autosport.model.logistics.Supplier.class,
                ru.sfedu.autosport.model.logistics.SupplyOrder.class,
                ru.sfedu.autosport.model.logistics.LogisticsTransport.class,
                Car.class,
                CarSetup.class,
                ru.sfedu.autosport.model.fleet.MaintenanceRecord.class,
                ru.sfedu.autosport.model.fleet.TireSet.class,
                ru.sfedu.autosport.model.fleet.TireUsageRecord.class,
                ru.sfedu.autosport.model.racing.Race.class,
                ru.sfedu.autosport.model.racing.RaceEntry.class);
    }
}
