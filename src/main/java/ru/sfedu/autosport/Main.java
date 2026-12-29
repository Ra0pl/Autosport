package ru.sfedu.autosport;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.history.HistoryContent;
import ru.sfedu.autosport.history.HistoryRepository;
import ru.sfedu.autosport.model.finance.FinanceCategory;
import ru.sfedu.autosport.model.finance.FinancialTransaction;
import ru.sfedu.autosport.model.finance.TransactionType;
import ru.sfedu.autosport.model.fleet.Car;
import ru.sfedu.autosport.model.fleet.CarRole;
import ru.sfedu.autosport.model.fleet.CarStatus;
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
import ru.sfedu.autosport.model.team.Driver;
import ru.sfedu.autosport.model.team.Engineer;
import ru.sfedu.autosport.model.team.Mechanic;
import ru.sfedu.autosport.model.team.Team;
import ru.sfedu.autosport.provider.IDataProvider;
import ru.sfedu.autosport.service.AutosportService;

/**
 * Command-line entry point of the Autosport application.
 * Supported commands: {@code help}, {@code config}, {@code demo}, {@code history}, {@code files}.
 */
public class Main {

    private static final Logger log = LogManager.getLogger(Main.class);

    private static final String HELP = String.join(System.lineSeparator(),
            "Autosport CLI",
            "Usage: java -jar Autosport.jar [command]",
            "Commands:",
            "  help    - show this help",
            "  config  - show loaded environment configuration",
            "  demo    - run an end-to-end business logic scenario (persisted in H2 and MongoDB)",
            "  history - show the latest 20 object history records from MongoDB",
            "  files   - save sample records through CSV and XML data providers",
            "  database- show H2 database tables and row counts",
            "  menu    - run interactive menu loop",
            "JVM options:",
            "  -Dconfig.path=environment.yml   environment configuration file",
            "  -Dlog4j.configurationFile=...   custom log4j2 configuration");

    private static final String MENU = String.join(System.lineSeparator(),
            "========== Autosport Menu ==========",
            "  1 - Показать справку",
            "  2 - Показать конфигурацию",
            "  3 - Запустить демо-сценарий",
            "  4 - Показать историю MongoDB",
            "  5 - Сохранить примеры CSV/XML",
            "  6 - Показать таблицы и счётчики H2",
            "  0 - Выход",
            "====================================");

    /**
     * Application entry point. Without arguments (or with {@code menu}) starts an
     * interactive menu loop; a single argument executes one command and exits.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        log.debug("main[0]: starting Autosport CLI with {} arguments", args == null ? 0 : args.length);
        try (AutosportClient client = new AutosportClient()) {
            if (args == null || args.length == 0 || "menu".equalsIgnoreCase(args[0].trim())) {
                runInteractiveMenu(client);
                return;
            }
            executeCommand(client, args[0]);
        } catch (RuntimeException ex) {
            log.error("Application failed: {}", ex.getMessage(), ex);
        }
    }

    private static void runInteractiveMenu(AutosportClient client) {
        log.info("{}{}{}", System.lineSeparator(), MENU, System.lineSeparator());
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))) {
            boolean running = true;
            while (running) {
                log.info("Выберите пункт меню: ");
                String line;
                try {
                    line = reader.readLine();
                } catch (IOException ex) {
                    log.error("Failed to read menu input: {}", ex.getMessage());
                    break;
                }
                if (line == null) {
                    log.info("Menu input closed, exiting");
                    break;
                }
                String choice = line.trim();
                if (choice.isEmpty()) {
                    continue;
                }
                running = handleMenuChoice(client, choice);
            }
        } catch (IOException ex) {
            log.error("Failed to close menu input: {}", ex.getMessage());
        }
    }

    private static boolean handleMenuChoice(AutosportClient client, String choice) {
        String normalized = choice.toLowerCase();
        if ("0".equals(normalized) || "exit".equals(normalized) || "quit".equals(normalized)
                || "q".equals(normalized) || "выход".equals(normalized)) {
            log.info("Выход из меню");
            return false;
        }
        try {
            switch (normalized) {
                case "1", "help" -> log.info("{}{}{}", System.lineSeparator(), HELP, System.lineSeparator());
                case "2", "config" -> showConfig(client);
                case "3", "demo" -> runDemo(client);
                case "4", "history" -> showHistory(client);
                case "5", "files" -> runFilesDemo(client);
                case "6", "database", "db" -> showDatabase(client);
                default -> log.error("Unknown menu item: {}", choice);
            }
        } catch (RuntimeException ex) {
            log.error("Menu action failed: {}", ex.getMessage(), ex);
        }
        log.info("{}{}{}", System.lineSeparator(), MENU, System.lineSeparator());
        return true;
    }

    private static void executeCommand(AutosportClient client, String rawCommand) {
        String command = rawCommand.trim().toLowerCase();
        switch (command) {
            case "help", "-h", "--help" -> log.info("{}{}{}", System.lineSeparator(), HELP,
                    System.lineSeparator());
            case "config" -> showConfig(client);
            case "demo" -> runDemo(client);
            case "history" -> showHistory(client);
            case "files" -> runFilesDemo(client);
            case "database", "db" -> showDatabase(client);
            default -> {
                log.error("Unknown command: {}", rawCommand);
                log.info("{}{}{}", System.lineSeparator(), HELP, System.lineSeparator());
            }
        }
    }

    private static void showConfig(AutosportClient client) {
        log.info("Environment configuration source: {}", client.getConfigManager().getSourcePath());
        log.info("app.name={}", client.getConfigValue("app.name", Constants.APP_NAME));
        log.info("app.currency={}", client.getConfigValue(Constants.APP_CURRENCY_KEY,
                Constants.DEFAULT_APP_CURRENCY));
        log.info("app.language={}", client.getConfigValue(Constants.APP_LANGUAGE_KEY,
                Constants.DEFAULT_APP_LANGUAGE));
        log.info("team.defaultBudgetLimit={}", client.getConfigValue(Constants.TEAM_DEFAULT_BUDGET_LIMIT_KEY,
                String.valueOf(Constants.DEFAULT_TEAM_BUDGET_LIMIT)));
        log.info("team.defaultChampionshipCategory={}", client.getConfigValue(
                Constants.TEAM_DEFAULT_CATEGORY_KEY, Constants.DEFAULT_TEAM_CATEGORY));
        log.info("db.url={}", client.getConfigValue(Constants.DB_URL_KEY, "not configured"));
        log.info("mongo.uri={}", client.getConfigValue(Constants.MONGO_URI_KEY, Constants.DEFAULT_MONGO_URI));
        log.info("mongo.database={}", client.getConfigValue(Constants.MONGO_DATABASE_KEY,
                Constants.DEFAULT_MONGO_DATABASE));
        log.info("mongo.collection={}", client.getConfigValue(Constants.MONGO_COLLECTION_KEY,
                Constants.DEFAULT_MONGO_COLLECTION));
        log.info("data.dir={}", client.getConfigValue(Constants.DATA_DIR_KEY, Constants.DEFAULT_DATA_DIR));
        log.info("data.csv.dir={}", client.getDataDirectory().resolve("csv"));
        log.info("data.xml.dir={}", client.getDataDirectory().resolve("xml"));
    }

    private static void showDatabase(AutosportClient client) {
        ru.sfedu.autosport.provider.jdbc.AutosportDatabase db = client.getDatabase().orElse(null);
        if (db == null) {
            log.error("Relational H2 database is not configured");
            return;
        }
        log.info("H2 database URL: {}", db.getH2Database().getJdbcUrl());
        log.info("TABLE | teams | {}", db.getTeamProvider().getAllRecords().size());
        log.info("TABLE | team_members | {}", db.getTeamMemberProvider().getAllRecords().size());
        log.info("TABLE | cars | {}", db.getCarProvider().getAllRecords().size());
        log.info("TABLE | car_setups | {}", db.getCarSetupProvider().getAllRecords().size());
        log.info("TABLE | maintenance_records | {}", db.getMaintenanceRecordProvider().getAllRecords().size());
        log.info("TABLE | tire_sets | {}", db.getTireSetProvider().getAllRecords().size());
        log.info("TABLE | tire_usage_records | {}", db.getTireUsageRecordProvider().getAllRecords().size());
        log.info("TABLE | races | {}", db.getRaceProvider().getAllRecords().size());
        log.info("TABLE | race_entries | {}", db.getRaceEntryProvider().getAllRecords().size());
        log.info("TABLE | financial_transactions | {}",
                db.getFinancialTransactionProvider().getAllRecords().size());
        log.info("TABLE | suppliers | {}", db.getSupplierProvider().getAllRecords().size());
        log.info("TABLE | supply_orders | {}", db.getSupplyOrderProvider().getAllRecords().size());
        log.info("TABLE | logistics_transports | {}", db.getLogisticsTransportProvider().getAllRecords().size());
    }

    private static void showHistory(AutosportClient client) {
        HistoryRepository repository = client.getHistoryRepository().orElse(null);
        if (repository == null) {
            log.error("MongoDB history repository is not configured");
            return;
        }
        try {
            List<HistoryContent> records = repository.findLatest(20);
            log.info("Latest object history records from MongoDB: {}", records.size());
            for (HistoryContent record : records) {
                log.info("HISTORY | id={} | created={} | actor={} | method={} | class={} | status={} | object={}",
                        record.getId(), record.getCreatedDate(), record.getActor(), record.getMethodName(),
                        record.getClassName(), record.getStatus(), record.getObject());
            }
        } catch (RuntimeException ex) {
            log.error("Failed to read object history from MongoDB: {}", ex.getMessage(), ex);
        }
    }

    private static void runFilesDemo(AutosportClient client) {
        log.info("=== CSV / XML data providers demo ===");
        Team team = new Team();
        team.setId(1L);
        team.setName("File Provider Demo Team");
        team.setBaseLocation("Rostov-on-Don");
        team.setFoundedYear(2010);
        team.setChampionshipCategory(client.getConfigValue(Constants.TEAM_DEFAULT_CATEGORY_KEY,
                Constants.DEFAULT_TEAM_CATEGORY));
        team.setBaseCurrency(client.getConfigValue(Constants.APP_CURRENCY_KEY, Constants.DEFAULT_APP_CURRENCY));
        team.setSeasonBudgetLimit(Double.parseDouble(client.getConfigValue(
                Constants.TEAM_DEFAULT_BUDGET_LIMIT_KEY,
                String.valueOf(Constants.DEFAULT_TEAM_BUDGET_LIMIT))));

        Car car = new Car();
        car.setId(1L);
        car.setChassisNumber("FILE-DEMO-001");
        car.setModel("Formula Touring F1");
        car.setManufacturer("Autosport Engineering");
        car.setEngineModel("V6 Turbo Hybrid");
        car.setHorsePower(750);
        car.setWeightKg(798.0);
        car.setMileageKm(1200.0);
        car.setRole(CarRole.RACE_CAR);
        car.setStatus(CarStatus.READY);
        car.setTeamId(team.getId());

        saveToProviders(client.createCsvDataProvider(Team.class), team);
        saveToProviders(client.createXmlDataProvider(Team.class), team);
        saveToProviders(client.createCsvDataProvider(Car.class), car);
        saveToProviders(client.createXmlDataProvider(Car.class), car);
        log.info("=== Files demo completed successfully ===");
    }

    private static <T> void saveToProviders(IDataProvider<T> provider, T record) {
        provider.initDataSource();
        T saved = provider.saveRecord(record);
        log.info("Saved {} record to {} (stored records: {})",
                provider.getEntityClass().getSimpleName(), provider.getDataSourcePath(),
                provider.getAllRecords().size());
        log.debug("Saved record: {}", saved);
    }

    private static void runDemo(AutosportClient client) {
        AutosportService service = client.getService();
        String runTag = Long.toString(System.currentTimeMillis());
        log.info("=== Autosport business logic demo ===");

        Team team = new Team();
        team.setName("Autosport Demo Team " + runTag);
        team.setBaseLocation("Rostov-on-Don");
        team.setFoundedYear(2010);
        team.setChampionshipCategory(client.getConfigValue(Constants.TEAM_DEFAULT_CATEGORY_KEY,
                Constants.DEFAULT_TEAM_CATEGORY));
        team.setBaseCurrency(client.getConfigValue(Constants.APP_CURRENCY_KEY, Constants.DEFAULT_APP_CURRENCY));
        team.setSeasonBudgetLimit(Double.parseDouble(client.getConfigValue(
                Constants.TEAM_DEFAULT_BUDGET_LIMIT_KEY,
                String.valueOf(Constants.DEFAULT_TEAM_BUDGET_LIMIT))));
        service.createTeam(team);

        LocalDate today = LocalDate.now();
        Engineer engineer = new Engineer();
        fillMember(engineer, "Ivan", "Petrov", "Sergeevich", today.minusYears(35),
                "RU", "+7-900-100-01-01", "ivan.petrov+" + runTag + "@autosport.example", today.minusYears(5), 8,
                150000.0);
        engineer.setCertificationLevel("FIA Grade A");
        service.registerTeamMember(team.getId(), engineer);
        service.assignEngineerSpecialization(engineer.getId(), "Chassis and tires", "FIA Grade A", true);

        Mechanic mechanic = new Mechanic();
        fillMember(mechanic, "Sergey", "Sidorov", "Ivanovich", today.minusYears(40),
                "RU", "+7-900-100-01-02", "sergey.sidorov+" + runTag + "@autosport.example", today.minusYears(7), 12,
                110000.0);
        mechanic.setPitStopRole("Wheel gun front-left");
        mechanic.setAssignedGarageBay(1);
        mechanic.setToolCertification("FIA Pit Stop Safety");
        service.registerTeamMember(team.getId(), mechanic);

        Driver driver = new Driver();
        fillMember(driver, "Alexey", "Smirnov", "Dmitrievich", today.minusYears(26),
                "RU", "+7-900-100-01-03", "alexey.smirnov+" + runTag + "@autosport.example", today.minusYears(3), 6,
                250000.0);
        driver.setLicenseNumber("FIA-RU-2026-044");
        driver.setLicenseExpiryDate(today.plusYears(2));
        driver.setRacingNumber(44);
        driver.setWeightKg(68.5);
        driver.setPreferredTireCompound(TireCompound.SOFT);
        driver.setMedicalCleared(true);
        service.registerTeamMember(team.getId(), driver);

        FinancialTransaction sponsorship = new FinancialTransaction();
        sponsorship.setTransactionDate(today.minusDays(10));
        sponsorship.setType(TransactionType.INCOME);
        sponsorship.setCategory(FinanceCategory.SPONSORSHIP);
        sponsorship.setAmount(5_000_000.0);
        sponsorship.setCurrency(team.getBaseCurrency());
        sponsorship.setInvoiceNumber("SP-001");
        sponsorship.setDescription("Season sponsorship payment");
        service.addFinancialTransaction(team.getId(), sponsorship);

        Car car = new Car();
        car.setChassisNumber("AUT-" + runTag);
        car.setModel("Formula Touring F1");
        car.setManufacturer("Autosport Engineering");
        car.setEngineModel("V6 Turbo Hybrid");
        car.setHorsePower(750);
        car.setWeightKg(798.0);
        car.setMileageKm(1200.0);
        car.setRole(CarRole.RACE_CAR);
        service.addCar(team.getId(), car);

        CarSetup firstSetup = createSetup("Monza low-downforce", TireCompound.SOFT, 22.5, 21.0, 75.0, 12.0);
        service.changeCarConfiguration(car.getId(), engineer.getId(), firstSetup);
        CarSetup secondSetup = createSetup("Monaco high-downforce", TireCompound.INTERMEDIATE, 23.0, 21.5, 60.0, 28.0);
        secondSetup.setVersionTag("monaco-qualifying");
        service.changeCarConfiguration(car.getId(), engineer.getId(), secondSetup);
        log.info("Saved setup versions for car: {}", service.getCarSetups(car.getId()).size());

        Race race = new Race();
        race.setChampionshipName("Autosport Touring Championship");
        race.setRoundNumber(1);
        race.setName("Rostov Grand Prix");
        race.setCountry("Russia");
        race.setTrackLocation("Rostov Raceway");
        race.setTrackLengthKm(4.2);
        race.setLapsCount(52);
        race.setRaceDate(today.plusDays(7));
        race.setTrackTempC(31.5);
        race.setMandatoryPitStops(1);
        service.createRace(race);

        RaceEntry entry = service.enterRace(race.getId(), driver.getId(), car.getId());
        service.recordRaceResult(race.getId(), entry.getId(), 1, "1:32.456", 1, true, null);

        LogisticsTransport transport = new LogisticsTransport();
        transport.setTransportType(TransportType.CAR_TRANSPORTER_TRUCK);
        transport.setDepartureLocation("Rostov-on-Don");
        transport.setDestinationLocation(race.getTrackLocation());
        transport.setDepartureDate(today.plusDays(1));
        transport.setArrivalDate(today.plusDays(2));
        transport.setCargoDescription("Race car " + car.getChassisNumber() + " and spare parts");
        transport.setPassengersCount(8);
        transport.setStatus(DeliveryStatus.PLANNED);
        service.addLogisticsTransport(team.getId(), race.getId(), transport);

        Supplier supplier = new Supplier();
        supplier.setCompanyName("Pirelli Demo Supplier");
        supplier.setSupplyCategory(SupplyCategory.TIRES);
        supplier.setContactPerson("Marco Rossi");
        supplier.setPhone("+39-000-000-000");
        supplier.setEmail("supply@example.com");
        supplier.setCountry("Italy");
        supplier.setContractNumber("SUP-2026-01");
        service.addSupplier(supplier);

        SupplyOrder order = new SupplyOrder();
        order.setOrderNumber("ORD-" + runTag);
        order.setCategory(SupplyCategory.TIRES);
        order.setOrderDate(today.minusDays(20));
        order.setExpectedDeliveryDate(today.minusDays(5));
        order.setActualDeliveryDate(today.minusDays(4));
        order.setItemDescription("Soft slick tire set");
        order.setQuantity(2);
        order.setUnitPrice(12000.0);
        order.setStatus(DeliveryStatus.DELIVERED);
        service.createSupplyOrder(team.getId(), supplier.getId(), order);

        TireSet tireSet = new TireSet();
        tireSet.setSetCode("TS-" + runTag);
        tireSet.setCompound(TireCompound.SOFT);
        tireSet.setReceivedDate(today.minusDays(4));
        tireSet.setWearPercent(0.0);
        tireSet.setTreadDepthMm(7.0);
        tireSet.setHeatCyclesCount(0);
        tireSet.setTotalMileageKm(0.0);
        service.addTireSet(order.getId(), tireSet);
        service.assignTireSetToCar(tireSet.getId(), car.getId());

        TireUsageRecord usage = new TireUsageRecord();
        usage.setSessionType(SessionType.RACE);
        usage.setUsageDate(race.getRaceDate());
        usage.setStintOrder(1);
        usage.setLapsCompleted(25);
        usage.setDistanceKm(105.0);
        usage.setWearBeforePercent(0.0);
        usage.setWearAfterPercent(42.0);
        usage.setHeatCyclesAdded(3);
        usage.setAvgTrackTempC(31.5);
        service.recordTireUsage(tireSet.getId(), entry.getId(), usage);

        MaintenanceRecord maintenance = service.planMaintenance(car.getId(), "Scheduled inspection",
                today.minusDays(3), "Check brakes and suspension");
        service.performMaintenance(maintenance.getId(), mechanic.getId(), today.minusDays(2),
                "Replaced front brake pads, checked suspension", true, 4.5, 45_000.0);

        Map<String, Object> driverReport = service.buildDriverPerformanceReport(driver.getId());
        log.info("Driver report: {}", driverReport);
        log.info("Car total costs: {}", service.calculateTotalCarCosts(car.getId()));
        log.info("Team balance: {}", service.getTeamBalance(team.getId()));
        log.info("Maintenance history records: {}",
                service.viewMaintenanceHistory(car.getId()).size());
        List<String> reportLines = List.of(service.buildAnalyticsReport(team.getId()).split("\\R"));
        reportLines.forEach(line -> log.info("ANALYTICS | {}", line));
        if (service.isHistoryEnabled() && client.getHistoryRepository().isPresent()) {
            try {
                log.info("MongoDB object history records stored: {}",
                        client.getHistoryRepository().get().count());
            } catch (RuntimeException ex) {
                log.warn("Failed to count MongoDB object history records: {}", ex.getMessage());
            }
        } else {
            log.warn("MongoDB object history was not recorded (storage is unavailable or disabled)");
        }
        log.info("=== Demo completed successfully ===");
    }

    private static void fillMember(ru.sfedu.autosport.model.team.TeamMember member, String firstName,
                                   String lastName, String middleName, LocalDate birthDate, String nationality,
                                   String phone, String email, LocalDate hireDate, int experienceYears,
                                   double salary) {
        member.setFirstName(firstName);
        member.setLastName(lastName);
        member.setMiddleName(middleName);
        member.setBirthDate(birthDate);
        member.setNationality(nationality);
        member.setPhone(phone);
        member.setEmail(email);
        member.setHireDate(hireDate);
        member.setExperienceYears(experienceYears);
        member.setSalary(salary);
        member.setActive(true);
    }

    private static CarSetup createSetup(String trackType, TireCompound compound, double frontPressure,
                                        double rearPressure, double rideHeight, double wingAngle) {
        CarSetup setup = new CarSetup();
        setup.setTrackType(trackType);
        setup.setTireCompound(compound);
        setup.setFrontTirePressurePsi(frontPressure);
        setup.setRearTirePressurePsi(rearPressure);
        setup.setFrontCamberDeg(-2.5);
        setup.setRearCamberDeg(-1.8);
        setup.setFrontWingAngle(wingAngle);
        setup.setRearWingAngle(wingAngle + 5.0);
        setup.setRideHeightMm(rideHeight);
        setup.setCreatedAt(LocalDateTime.now());
        return setup;
    }
}
