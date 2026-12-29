package ru.sfedu.autosport;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.exception.ValidationException;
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
import ru.sfedu.autosport.model.team.AdminStaff;
import ru.sfedu.autosport.model.team.Coach;
import ru.sfedu.autosport.model.team.Driver;
import ru.sfedu.autosport.model.team.Engineer;
import ru.sfedu.autosport.model.team.Mechanic;
import ru.sfedu.autosport.model.team.MedicalStaff;
import ru.sfedu.autosport.model.team.Team;
import ru.sfedu.autosport.model.team.TeamMember;
import ru.sfedu.autosport.service.AutosportService;

/**
 * Interactive console interface exposing full CRUD operations and business
 * scenarios of the Autosport application in hierarchical text menus.
 * All output is written through log4j2; menu labels are ASCII to avoid
 * Windows console encoding issues.
 */
public class ConsoleMenu {

    private static final Logger log = LogManager.getLogger(ConsoleMenu.class);

    private static final String MAIN_MENU = String.join(System.lineSeparator(),
            "========== Autosport Menu ==========",
            "  1 - Teams (CRUD, balance, analytics)",
            "  2 - Team members (CRUD, engineer specialization)",
            "  3 - Cars (CRUD, decommission)",
            "  4 - Car setups (CRUD)",
            "  5 - Maintenance (CRUD, perform)",
            "  6 - Races (CRUD)",
            "  7 - Race entries and results (CRUD)",
            "  8 - Finance (CRUD, team balance)",
            "  9 - Suppliers (CRUD)",
            " 10 - Supply orders (CRUD)",
            " 11 - Logistics transports (CRUD)",
            " 12 - Tire sets (CRUD, assign to car)",
            " 13 - Tire usages (CRUD)",
            " 14 - Analytics and reports",
            " 15 - H2 database tables and row counts",
            " 16 - MongoDB history",
            " 17 - CSV/XML file providers demo",
            " 18 - Run full demo scenario",
            " 19 - Show configuration",
            " 20 - Show help",
            "  0 - Exit",
            "====================================");

    private static final String TEAM_MENU = String.join(System.lineSeparator(),
            "----- Teams -----",
            " 1 - List all teams",
            " 2 - Find team by id",
            " 3 - Create team",
            " 4 - Update team",
            " 5 - Delete team",
            " 6 - Show team balance",
            " 7 - Show team analytics report",
            " 0 - Back");

    private static final String MEMBER_MENU = String.join(System.lineSeparator(),
            "----- Team members -----",
            " 1 - List all members",
            " 2 - Find member by id",
            " 3 - Register member",
            " 4 - Update member",
            " 5 - Remove member",
            " 6 - Assign engineer specialization",
            " 0 - Back");

    private static final String CAR_MENU = String.join(System.lineSeparator(),
            "----- Cars -----",
            " 1 - List all cars",
            " 2 - Find car by id",
            " 3 - Add car",
            " 4 - Update car",
            " 5 - Delete car",
            " 6 - Decommission car",
            " 7 - Show car setups",
            " 0 - Back");

    private static final String SETUP_MENU = String.join(System.lineSeparator(),
            "----- Car setups -----",
            " 1 - List all setups",
            " 2 - List setups for car",
            " 3 - Find setup by id",
            " 4 - Create setup (change car configuration)",
            " 5 - Update setup",
            " 6 - Delete setup",
            " 0 - Back");

    private static final String MAINTENANCE_MENU = String.join(System.lineSeparator(),
            "----- Maintenance -----",
            " 1 - List all maintenance records",
            " 2 - List maintenance for car",
            " 3 - Find record by id",
            " 4 - Plan maintenance",
            " 5 - Perform maintenance",
            " 6 - Update planned maintenance",
            " 7 - Delete maintenance record",
            " 0 - Back");

    private static final String RACE_MENU = String.join(System.lineSeparator(),
            "----- Races -----",
            " 1 - List all races",
            " 2 - Find race by id",
            " 3 - Create race",
            " 4 - Update race",
            " 5 - Delete race",
            " 6 - List entries of race",
            " 0 - Back");

    private static final String ENTRY_MENU = String.join(System.lineSeparator(),
            "----- Race entries -----",
            " 1 - List all race entries",
            " 2 - List entries of race",
            " 3 - Find entry by id",
            " 4 - Enter race (driver + car)",
            " 5 - Record race result",
            " 6 - Update entry details",
            " 7 - Delete race entry",
            " 0 - Back");

    private static final String FINANCE_MENU = String.join(System.lineSeparator(),
            "----- Finance -----",
            " 1 - List all transactions",
            " 2 - List transactions by team",
            " 3 - Find transaction by id",
            " 4 - Add transaction",
            " 5 - Update transaction",
            " 6 - Delete transaction",
            " 7 - Show team balance",
            " 0 - Back");

    private static final String SUPPLIER_MENU = String.join(System.lineSeparator(),
            "----- Suppliers -----",
            " 1 - List all suppliers",
            " 2 - Find supplier by id",
            " 3 - Add supplier",
            " 4 - Update supplier",
            " 5 - Delete supplier",
            " 0 - Back");

    private static final String ORDER_MENU = String.join(System.lineSeparator(),
            "----- Supply orders -----",
            " 1 - List all supply orders",
            " 2 - Find supply order by id",
            " 3 - Create supply order",
            " 4 - Update supply order",
            " 5 - Delete supply order",
            " 0 - Back");

    private static final String LOGISTICS_MENU = String.join(System.lineSeparator(),
            "----- Logistics transports -----",
            " 1 - List all transports",
            " 2 - Find transport by id",
            " 3 - Add transport",
            " 4 - Update transport",
            " 5 - Delete transport",
            " 0 - Back");

    private static final String TIRE_SET_MENU = String.join(System.lineSeparator(),
            "----- Tire sets -----",
            " 1 - List all tire sets",
            " 2 - Find tire set by id",
            " 3 - Add tire set",
            " 4 - Update tire set",
            " 5 - Assign tire set to car",
            " 6 - Delete tire set",
            " 0 - Back");

    private static final String TIRE_USAGE_MENU = String.join(System.lineSeparator(),
            "----- Tire usages -----",
            " 1 - List all tire usages",
            " 2 - List usages of tire set",
            " 3 - Find usage by id",
            " 4 - Record tire usage",
            " 5 - Update tire usage",
            " 6 - Delete tire usage",
            " 0 - Back");

    private static final String ANALYTICS_MENU = String.join(System.lineSeparator(),
            "----- Analytics -----",
            " 1 - Driver performance report",
            " 2 - Team analytics report",
            " 3 - Total car costs",
            " 4 - Team balance",
            " 5 - Points for finish position",
            " 0 - Back");

    private final AutosportClient client;
    private final AutosportService service;
    private final BufferedReader reader;
    private boolean eof;

    /**
     * Creates an interactive menu bound to the supplied client.
     *
     * @param client initialized Autosport client
     */
    public ConsoleMenu(AutosportClient client) {
        this.client = Objects.requireNonNull(client, "client");
        this.service = client.getService();
        this.reader = new BufferedReader(new InputStreamReader(System.in));
    }

    /**
     * Starts the main interactive menu loop and returns when the user selects exit
     * or the input stream is closed.
     */
    public void run() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::teamsMenu);
        actions.put("2", this::membersMenu);
        actions.put("3", this::carsMenu);
        actions.put("4", this::setupsMenu);
        actions.put("5", this::maintenanceMenu);
        actions.put("6", this::racesMenu);
        actions.put("7", this::entriesMenu);
        actions.put("8", this::financeMenu);
        actions.put("9", this::suppliersMenu);
        actions.put("10", this::ordersMenu);
        actions.put("11", this::logisticsMenu);
        actions.put("12", this::tireSetsMenu);
        actions.put("13", this::tireUsagesMenu);
        actions.put("14", this::analyticsMenu);
        actions.put("15", () -> Main.showDatabase(client));
        actions.put("16", () -> Main.showHistory(client));
        actions.put("17", () -> Main.runFilesDemo(client));
        actions.put("18", () -> Main.runDemo(client));
        actions.put("19", () -> Main.showConfig(client));
        actions.put("20", () -> log.info("{}{}{}", System.lineSeparator(), Main.HELP,
                System.lineSeparator()));
        runLoop(MAIN_MENU, actions);
        log.info("Application closed");
    }

    // ---------------------------------------------------------------------
    // Submenus
    // ---------------------------------------------------------------------

    private void teamsMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listTeams);
        actions.put("2", this::findTeam);
        actions.put("3", this::createTeamInteractive);
        actions.put("4", this::updateTeamInteractive);
        actions.put("5", this::deleteTeamInteractive);
        actions.put("6", this::teamBalanceInteractive);
        actions.put("7", this::teamAnalyticsInteractive);
        runLoop(TEAM_MENU, actions);
    }

    private void membersMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listMembers);
        actions.put("2", this::findMember);
        actions.put("3", this::createMemberInteractive);
        actions.put("4", this::updateMemberInteractive);
        actions.put("5", this::removeMemberInteractive);
        actions.put("6", this::assignEngineerSpecializationInteractive);
        runLoop(MEMBER_MENU, actions);
    }

    private void carsMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listCars);
        actions.put("2", this::findCar);
        actions.put("3", this::createCarInteractive);
        actions.put("4", this::updateCarInteractive);
        actions.put("5", this::deleteCarInteractive);
        actions.put("6", this::decommissionCarInteractive);
        actions.put("7", this::listCarSetupsInteractive);
        runLoop(CAR_MENU, actions);
    }

    private void setupsMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listSetups);
        actions.put("2", this::listSetupsForCarInteractive);
        actions.put("3", this::findSetup);
        actions.put("4", this::createSetupInteractive);
        actions.put("5", this::updateSetupInteractive);
        actions.put("6", this::deleteSetupInteractive);
        runLoop(SETUP_MENU, actions);
    }

    private void maintenanceMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listMaintenance);
        actions.put("2", this::listMaintenanceForCarInteractive);
        actions.put("3", this::findMaintenance);
        actions.put("4", this::planMaintenanceInteractive);
        actions.put("5", this::performMaintenanceInteractive);
        actions.put("6", this::updateMaintenanceInteractive);
        actions.put("7", this::deleteMaintenanceInteractive);
        runLoop(MAINTENANCE_MENU, actions);
    }

    private void racesMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listRaces);
        actions.put("2", this::findRace);
        actions.put("3", this::createRaceInteractive);
        actions.put("4", this::updateRaceInteractive);
        actions.put("5", this::deleteRaceInteractive);
        actions.put("6", this::listRaceEntriesForRaceInteractive);
        runLoop(RACE_MENU, actions);
    }

    private void entriesMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listAllEntries);
        actions.put("2", this::listRaceEntriesForRaceInteractive);
        actions.put("3", this::findEntry);
        actions.put("4", this::enterRaceInteractive);
        actions.put("5", this::recordRaceResultInteractive);
        actions.put("6", this::updateEntryInteractive);
        actions.put("7", this::deleteEntryInteractive);
        runLoop(ENTRY_MENU, actions);
    }

    private void financeMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listAllTransactions);
        actions.put("2", this::listTransactionsForTeamInteractive);
        actions.put("3", this::findTransaction);
        actions.put("4", this::addTransactionInteractive);
        actions.put("5", this::updateTransactionInteractive);
        actions.put("6", this::deleteTransactionInteractive);
        actions.put("7", this::teamBalanceInteractive);
        runLoop(FINANCE_MENU, actions);
    }

    private void suppliersMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listSuppliers);
        actions.put("2", this::findSupplier);
        actions.put("3", this::addSupplierInteractive);
        actions.put("4", this::updateSupplierInteractive);
        actions.put("5", this::deleteSupplierInteractive);
        runLoop(SUPPLIER_MENU, actions);
    }

    private void ordersMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listOrders);
        actions.put("2", this::findOrder);
        actions.put("3", this::createOrderInteractive);
        actions.put("4", this::updateOrderInteractive);
        actions.put("5", this::deleteOrderInteractive);
        runLoop(ORDER_MENU, actions);
    }

    private void logisticsMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listTransports);
        actions.put("2", this::findTransport);
        actions.put("3", this::addTransportInteractive);
        actions.put("4", this::updateTransportInteractive);
        actions.put("5", this::deleteTransportInteractive);
        runLoop(LOGISTICS_MENU, actions);
    }

    private void tireSetsMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listTireSets);
        actions.put("2", this::findTireSet);
        actions.put("3", this::addTireSetInteractive);
        actions.put("4", this::updateTireSetInteractive);
        actions.put("5", this::assignTireSetInteractive);
        actions.put("6", this::deleteTireSetInteractive);
        runLoop(TIRE_SET_MENU, actions);
    }

    private void tireUsagesMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::listAllTireUsages);
        actions.put("2", this::listTireUsagesForSetInteractive);
        actions.put("3", this::findTireUsage);
        actions.put("4", this::recordTireUsageInteractive);
        actions.put("5", this::updateTireUsageInteractive);
        actions.put("6", this::deleteTireUsageInteractive);
        runLoop(TIRE_USAGE_MENU, actions);
    }

    private void analyticsMenu() {
        Map<String, MenuAction> actions = new LinkedHashMap<>();
        actions.put("1", this::driverPerformanceReportInteractive);
        actions.put("2", this::teamAnalyticsInteractive);
        actions.put("3", this::carCostsInteractive);
        actions.put("4", this::teamBalanceInteractive);
        actions.put("5", this::pointsInteractive);
        runLoop(ANALYTICS_MENU, actions);
    }

    // ---------------------------------------------------------------------
    // Teams
    // ---------------------------------------------------------------------

    private void listTeams() {
        List<Team> teams = service.getAllTeams();
        log.info("Teams: {}", teams.size());
        teams.forEach(team -> log.info("{}", team));
    }

    private void findTeam() {
        long id = askLong("Team id", 1L);
        if (eof) {
            return;
        }
        service.getTeamById(id).ifPresentOrElse(team -> log.info("{}", team),
                () -> log.warn("Team not found: id={}", id));
    }

    private Team defaultTeam() {
        Team team = new Team();
        team.setName(null);
        team.setBaseLocation(null);
        team.setFoundedYear(2020);
        team.setChampionshipCategory(client.getConfigValue(Constants.TEAM_DEFAULT_CATEGORY_KEY,
                Constants.DEFAULT_TEAM_CATEGORY));
        team.setBaseCurrency(client.getConfigValue(Constants.APP_CURRENCY_KEY,
                Constants.DEFAULT_APP_CURRENCY));
        team.setSeasonBudgetLimit(Double.parseDouble(client.getConfigValue(
                Constants.TEAM_DEFAULT_BUDGET_LIMIT_KEY,
                String.valueOf(Constants.DEFAULT_TEAM_BUDGET_LIMIT))));
        team.setCurrentBalance(0.0);
        return team;
    }

    private Team copyTeam(Team source) {
        Team copy = new Team();
        copy.setId(source.getId());
        copy.setName(source.getName());
        copy.setBaseLocation(source.getBaseLocation());
        copy.setFoundedYear(source.getFoundedYear());
        copy.setChampionshipCategory(source.getChampionshipCategory());
        copy.setBaseCurrency(source.getBaseCurrency());
        copy.setSeasonBudgetLimit(source.getSeasonBudgetLimit());
        copy.setCurrentBalance(source.getCurrentBalance());
        return copy;
    }

    private void promptTeam(Team team) {
        team.setName(askText("Name", team.getName(), true));
        team.setBaseLocation(askText("Base location", team.getBaseLocation(), true));
        team.setFoundedYear(askInt("Founded year", team.getFoundedYear()));
        team.setChampionshipCategory(askText("Championship category",
                team.getChampionshipCategory(), true));
        team.setBaseCurrency(askText("Base currency", team.getBaseCurrency(), true));
        team.setSeasonBudgetLimit(askDouble("Season budget limit", team.getSeasonBudgetLimit()));
    }

    private void createTeamInteractive() {
        Team team = defaultTeam();
        promptTeam(team);
        if (eof) {
            return;
        }
        log.info("Created: {}", service.createTeam(team));
    }

    private void updateTeamInteractive() {
        long id = askLong("Team id", 1L);
        if (eof) {
            return;
        }
        Team existing = service.getTeamById(id).orElse(null);
        if (existing == null) {
            log.warn("Team not found: id={}", id);
            return;
        }
        Team updated = copyTeam(existing);
        promptTeam(updated);
        if (eof) {
            return;
        }
        log.info("Updated: {}", service.updateTeam(id, updated));
    }

    private void deleteTeamInteractive() {
        long id = askLong("Team id", 1L);
        if (eof || !confirm("Delete team id=" + id + " and its dependent records?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Team id={} deleted: {}", id, service.deleteTeam(id));
    }

    private void teamBalanceInteractive() {
        long id = askLong("Team id", 1L);
        if (eof) {
            return;
        }
        log.info("Team id={} balance: {}", id, service.getTeamBalance(id));
    }

    private void teamAnalyticsInteractive() {
        long id = askLong("Team id", 1L);
        if (eof) {
            return;
        }
        String report = service.buildAnalyticsReport(id);
        for (String line : report.split("\\R")) {
            log.info("REPORT | {}", line);
        }
    }

    // ---------------------------------------------------------------------
    // Team members
    // ---------------------------------------------------------------------

    private void listMembers() {
        List<TeamMember> members = service.getAllMembers();
        log.info("Team members: {}", members.size());
        members.forEach(member -> log.info("{}", member));
    }

    private void findMember() {
        long id = askLong("Member id", 1L);
        if (eof) {
            return;
        }
        service.getMemberById(id).ifPresentOrElse(member -> log.info("{}", member),
                () -> log.warn("Team member not found: id={}", id));
    }

    private TeamMember createMemberByType(String type) {
        switch (type) {
            case "DRIVER":
                Driver driver = new Driver();
                driver.setLicenseNumber("FIA-RU-2026-001");
                driver.setLicenseExpiryDate(LocalDate.now().plusYears(2));
                driver.setRacingNumber(1);
                driver.setWeightKg(70.0);
                driver.setPreferredTireCompound(TireCompound.SOFT);
                driver.setTotalPoints(0);
                driver.setWinsCount(0);
                driver.setMedicalCleared(true);
                return driver;
            case "ENGINEER":
                Engineer engineer = new Engineer();
                engineer.setSpecialization("Chassis and tires");
                engineer.setCertificationLevel("FIA Grade A");
                engineer.setTireSpecialist(false);
                return engineer;
            case "MECHANIC":
                Mechanic mechanic = new Mechanic();
                mechanic.setPitStopRole("Wheel gun");
                mechanic.setAssignedGarageBay(1);
                mechanic.setToolCertification("FIA Pit Stop Safety");
                return mechanic;
            case "COACH":
                Coach coach = new Coach();
                coach.setTrainingFocus("Race craft");
                coach.setCoachingLicense("FIA Coach");
                return coach;
            case "ADMINSTAFF":
                AdminStaff adminStaff = new AdminStaff();
                adminStaff.setDepartment("Operations");
                adminStaff.setPositionTitle("Team manager");
                adminStaff.setAccessLevel("STANDARD");
                return adminStaff;
            case "MEDICALSTAFF":
                MedicalStaff medicalStaff = new MedicalStaff();
                medicalStaff.setMedicalSpecialty("Emergency medicine");
                medicalStaff.setMedicalLicenseId("MED-001");
                medicalStaff.setEmergencyCertified(true);
                return medicalStaff;
            default:
                throw new ValidationException("Unknown member type: " + type);
        }
    }

    private TeamMember newMemberInstance(TeamMember source) {
        TeamMember target;
        if (source instanceof Driver) {
            target = new Driver();
        } else if (source instanceof Engineer) {
            target = new Engineer();
        } else if (source instanceof Mechanic) {
            target = new Mechanic();
        } else if (source instanceof Coach) {
            target = new Coach();
        } else if (source instanceof AdminStaff) {
            target = new AdminStaff();
        } else if (source instanceof MedicalStaff) {
            target = new MedicalStaff();
        } else {
            throw new ValidationException("Unsupported member class: " + source.getClass().getSimpleName());
        }
        copyMember(source, target);
        return target;
    }

    private void copyMember(TeamMember source, TeamMember target) {
        target.setId(source.getId());
        target.setTeamId(source.getTeamId());
        target.setFirstName(source.getFirstName());
        target.setLastName(source.getLastName());
        target.setMiddleName(source.getMiddleName());
        target.setBirthDate(source.getBirthDate());
        target.setNationality(source.getNationality());
        target.setPhone(source.getPhone());
        target.setEmail(source.getEmail());
        target.setHireDate(source.getHireDate());
        target.setExperienceYears(source.getExperienceYears());
        target.setSalary(source.getSalary());
        target.setActive(source.isActive());
        if (source instanceof Driver from && target instanceof Driver to) {
            to.setLicenseNumber(from.getLicenseNumber());
            to.setLicenseExpiryDate(from.getLicenseExpiryDate());
            to.setRacingNumber(from.getRacingNumber());
            to.setWeightKg(from.getWeightKg());
            to.setPreferredTireCompound(from.getPreferredTireCompound());
            to.setTotalPoints(from.getTotalPoints());
            to.setWinsCount(from.getWinsCount());
            to.setMedicalCleared(from.isMedicalCleared());
        } else if (source instanceof Engineer from && target instanceof Engineer to) {
            to.setSpecialization(from.getSpecialization());
            to.setCertificationLevel(from.getCertificationLevel());
            to.setTireSpecialist(from.isTireSpecialist());
        } else if (source instanceof Mechanic from && target instanceof Mechanic to) {
            to.setPitStopRole(from.getPitStopRole());
            to.setAssignedGarageBay(from.getAssignedGarageBay());
            to.setToolCertification(from.getToolCertification());
        } else if (source instanceof Coach from && target instanceof Coach to) {
            to.setTrainingFocus(from.getTrainingFocus());
            to.setCoachingLicense(from.getCoachingLicense());
        } else if (source instanceof AdminStaff from && target instanceof AdminStaff to) {
            to.setDepartment(from.getDepartment());
            to.setPositionTitle(from.getPositionTitle());
            to.setAccessLevel(from.getAccessLevel());
        } else if (source instanceof MedicalStaff from && target instanceof MedicalStaff to) {
            to.setMedicalSpecialty(from.getMedicalSpecialty());
            to.setMedicalLicenseId(from.getMedicalLicenseId());
            to.setEmergencyCertified(from.isEmergencyCertified());
        }
    }

    private void applyMemberDefaults(TeamMember member) {
        member.setActive(true);
        member.setBirthDate(LocalDate.now().minusYears(30));
        member.setHireDate(LocalDate.now().minusYears(1));
        member.setNationality("RU");
        member.setPhone("+7-900-000-00-00");
        member.setEmail("member" + System.currentTimeMillis() + "@autosport.example");
        member.setExperienceYears(0);
        member.setSalary(100000.0);
    }

    private void promptMember(TeamMember member) {
        member.setFirstName(askText("First name", member.getFirstName(), true));
        member.setLastName(askText("Last name", member.getLastName(), true));
        member.setMiddleName(askText("Middle name", member.getMiddleName(), false));
        member.setBirthDate(askDate("Birth date", member.getBirthDate(), true));
        member.setNationality(askText("Nationality", member.getNationality(), true));
        member.setPhone(askText("Phone", member.getPhone(), true));
        member.setEmail(askText("Email", member.getEmail(), true));
        member.setHireDate(askDate("Hire date", member.getHireDate(), true));
        member.setExperienceYears(askInt("Experience years", member.getExperienceYears()));
        member.setSalary(askDouble("Salary", member.getSalary()));
        if (member instanceof Driver driver) {
            driver.setLicenseNumber(askText("License number", driver.getLicenseNumber(), true));
            driver.setLicenseExpiryDate(askDate("License expiry date",
                    driver.getLicenseExpiryDate(), true));
            driver.setRacingNumber(askInt("Racing number", driver.getRacingNumber()));
            driver.setWeightKg(askDouble("Weight kg", driver.getWeightKg()));
            driver.setPreferredTireCompound(askEnum("Preferred tire compound", TireCompound.class,
                    driver.getPreferredTireCompound()));
            driver.setMedicalCleared(askBoolean("Medical cleared", driver.isMedicalCleared()));
        } else if (member instanceof Engineer engineer) {
            engineer.setSpecialization(askText("Specialization", engineer.getSpecialization(), false));
            engineer.setCertificationLevel(askText("Certification level",
                    engineer.getCertificationLevel(), false));
            engineer.setTireSpecialist(askBoolean("Tire specialist", engineer.isTireSpecialist()));
        } else if (member instanceof Mechanic mechanic) {
            mechanic.setPitStopRole(askText("Pit stop role", mechanic.getPitStopRole(), false));
            mechanic.setAssignedGarageBay(askInt("Assigned garage bay",
                    mechanic.getAssignedGarageBay()));
            mechanic.setToolCertification(askText("Tool certification",
                    mechanic.getToolCertification(), false));
        } else if (member instanceof Coach coach) {
            coach.setTrainingFocus(askText("Training focus", coach.getTrainingFocus(), false));
            coach.setCoachingLicense(askText("Coaching license", coach.getCoachingLicense(), false));
        } else if (member instanceof AdminStaff adminStaff) {
            adminStaff.setDepartment(askText("Department", adminStaff.getDepartment(), false));
            adminStaff.setPositionTitle(askText("Position title",
                    adminStaff.getPositionTitle(), false));
            adminStaff.setAccessLevel(askText("Access level", adminStaff.getAccessLevel(), false));
        } else if (member instanceof MedicalStaff medicalStaff) {
            medicalStaff.setMedicalSpecialty(askText("Medical specialty",
                    medicalStaff.getMedicalSpecialty(), false));
            medicalStaff.setMedicalLicenseId(askText("Medical license id",
                    medicalStaff.getMedicalLicenseId(), false));
            medicalStaff.setEmergencyCertified(askBoolean("Emergency certified",
                    medicalStaff.isEmergencyCertified()));
        }
    }

    private void createMemberInteractive() {
        long teamId = askLong("Team id", 1L);
        String type = askText("Member type (DRIVER, ENGINEER, MECHANIC, COACH, ADMINSTAFF, MEDICALSTAFF)",
                "DRIVER", true);
        if (eof) {
            return;
        }
        TeamMember member = createMemberByType(type.toUpperCase());
        applyMemberDefaults(member);
        promptMember(member);
        if (eof) {
            return;
        }
        log.info("Registered: {}", service.registerTeamMember(teamId, member));
    }

    private void updateMemberInteractive() {
        long id = askLong("Member id", 1L);
        if (eof) {
            return;
        }
        TeamMember existing = service.getMemberById(id).orElse(null);
        if (existing == null) {
            log.warn("Team member not found: id={}", id);
            return;
        }
        TeamMember updated = newMemberInstance(existing);
        promptMember(updated);
        if (eof) {
            return;
        }
        log.info("Updated: {}", service.updateTeamMember(id, updated));
    }

    private void removeMemberInteractive() {
        long id = askLong("Member id", 1L);
        if (eof || !confirm("Remove team member id=" + id + "?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Team member id={} removed: {}", id, service.removeTeamMember(id));
    }

    private void assignEngineerSpecializationInteractive() {
        long memberId = askLong("Engineer member id", 1L);
        String specialization = askText("Specialization", "Chassis and tires", true);
        String certification = askText("Certification level", "FIA Grade A", true);
        boolean tireSpecialist = askBoolean("Tire specialist", false);
        if (eof) {
            return;
        }
        log.info("Updated engineer: {}",
                service.assignEngineerSpecialization(memberId, specialization,
                        certification, tireSpecialist));
    }

    // ---------------------------------------------------------------------
    // Cars and setups
    // ---------------------------------------------------------------------

    private void listCars() {
        List<Car> cars = service.getAllCars();
        log.info("Cars: {}", cars.size());
        cars.forEach(car -> log.info("{}", car));
    }

    private void findCar() {
        long id = askLong("Car id", 1L);
        if (eof) {
            return;
        }
        service.getCarById(id).ifPresentOrElse(car -> log.info("{}", car),
                () -> log.warn("Car not found: id={}", id));
    }

    private Car defaultCar() {
        Car car = new Car();
        car.setChassisNumber(null);
        car.setModel("Formula Touring F1");
        car.setManufacturer("Autosport Engineering");
        car.setEngineModel("V6 Turbo Hybrid");
        car.setHorsePower(750);
        car.setWeightKg(798.0);
        car.setMileageKm(0.0);
        car.setRole(CarRole.RACE_CAR);
        return car;
    }

    private Car copyCar(Car source) {
        Car copy = new Car();
        copy.setId(source.getId());
        copy.setChassisNumber(source.getChassisNumber());
        copy.setModel(source.getModel());
        copy.setManufacturer(source.getManufacturer());
        copy.setEngineModel(source.getEngineModel());
        copy.setHorsePower(source.getHorsePower());
        copy.setWeightKg(source.getWeightKg());
        copy.setMileageKm(source.getMileageKm());
        copy.setRole(source.getRole());
        copy.setStatus(source.getStatus());
        copy.setTeamId(source.getTeamId());
        return copy;
    }

    private void promptCar(Car car) {
        car.setChassisNumber(askText("Chassis number", car.getChassisNumber(), true));
        car.setModel(askText("Model", car.getModel(), true));
        car.setManufacturer(askText("Manufacturer", car.getManufacturer(), true));
        car.setEngineModel(askText("Engine model", car.getEngineModel(), false));
        car.setHorsePower(askInt("Horse power", car.getHorsePower()));
        car.setWeightKg(askDouble("Weight kg", car.getWeightKg()));
        car.setMileageKm(askDouble("Mileage km", car.getMileageKm()));
        car.setRole(askEnum("Role", CarRole.class, car.getRole()));
    }

    private void createCarInteractive() {
        long teamId = askLong("Team id", 1L);
        if (eof) {
            return;
        }
        Car car = defaultCar();
        promptCar(car);
        if (eof) {
            return;
        }
        log.info("Added: {}", service.addCar(teamId, car));
    }

    private void updateCarInteractive() {
        long id = askLong("Car id", 1L);
        if (eof) {
            return;
        }
        Car existing = service.getCarById(id).orElse(null);
        if (existing == null) {
            log.warn("Car not found: id={}", id);
            return;
        }
        Car updated = copyCar(existing);
        promptCar(updated);
        if (eof) {
            return;
        }
        log.info("Updated: {}", service.updateCar(id, updated));
    }

    private void deleteCarInteractive() {
        long id = askLong("Car id", 1L);
        if (eof || !confirm("Delete car id=" + id + " and its setups, maintenance and entries?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Car id={} deleted: {}", id, service.deleteCar(id));
    }

    private void decommissionCarInteractive() {
        long id = askLong("Car id", 1L);
        if (eof) {
            return;
        }
        log.info("Decommissioned: {}", service.decommissionCar(id));
    }

    private void listCarSetupsInteractive() {
        long carId = askLong("Car id", 1L);
        if (eof) {
            return;
        }
        List<CarSetup> setups = service.getCarSetups(carId);
        log.info("Setups for car id={}: {}", carId, setups.size());
        setups.forEach(setup -> log.info("{}", setup));
    }

    private void listSetups() {
        List<CarSetup> setups = service.getAllCarSetups();
        log.info("Car setups: {}", setups.size());
        setups.forEach(setup -> log.info("{}", setup));
    }

    private void listSetupsForCarInteractive() {
        listCarSetupsInteractive();
    }

    private void findSetup() {
        long id = askLong("Setup id", 1L);
        if (eof) {
            return;
        }
        service.getCarSetupById(id).ifPresentOrElse(setup -> log.info("{}", setup),
                () -> log.warn("Car setup not found: id={}", id));
    }

    private CarSetup defaultSetup() {
        CarSetup setup = new CarSetup();
        setup.setVersionTag(null);
        setup.setTrackType(null);
        setup.setTireCompound(TireCompound.MEDIUM);
        setup.setFrontTirePressurePsi(22.5);
        setup.setRearTirePressurePsi(21.0);
        setup.setFrontCamberDeg(-2.5);
        setup.setRearCamberDeg(-1.8);
        setup.setFrontWingAngle(10.0);
        setup.setRearWingAngle(15.0);
        setup.setRideHeightMm(70.0);
        setup.setCreatedAt(LocalDateTime.now());
        return setup;
    }

    private CarSetup copySetup(CarSetup source) {
        CarSetup copy = new CarSetup();
        copy.setId(source.getId());
        copy.setVersionTag(source.getVersionTag());
        copy.setTrackType(source.getTrackType());
        copy.setTireCompound(source.getTireCompound());
        copy.setFrontTirePressurePsi(source.getFrontTirePressurePsi());
        copy.setRearTirePressurePsi(source.getRearTirePressurePsi());
        copy.setFrontCamberDeg(source.getFrontCamberDeg());
        copy.setRearCamberDeg(source.getRearCamberDeg());
        copy.setFrontWingAngle(source.getFrontWingAngle());
        copy.setRearWingAngle(source.getRearWingAngle());
        copy.setRideHeightMm(source.getRideHeightMm());
        copy.setCreatedAt(source.getCreatedAt());
        copy.setCarId(source.getCarId());
        copy.setEngineerId(source.getEngineerId());
        return copy;
    }

    private void promptSetup(CarSetup setup) {
        setup.setVersionTag(askText("Version tag", setup.getVersionTag(), false));
        setup.setTrackType(askText("Track type", setup.getTrackType(), true));
        setup.setTireCompound(askEnum("Tire compound", TireCompound.class, setup.getTireCompound()));
        setup.setFrontTirePressurePsi(askDouble("Front tire pressure psi",
                setup.getFrontTirePressurePsi()));
        setup.setRearTirePressurePsi(askDouble("Rear tire pressure psi",
                setup.getRearTirePressurePsi()));
        setup.setFrontCamberDeg(askDouble("Front camber deg", setup.getFrontCamberDeg()));
        setup.setRearCamberDeg(askDouble("Rear camber deg", setup.getRearCamberDeg()));
        setup.setFrontWingAngle(askDouble("Front wing angle", setup.getFrontWingAngle()));
        setup.setRearWingAngle(askDouble("Rear wing angle", setup.getRearWingAngle()));
        setup.setRideHeightMm(askDouble("Ride height mm", setup.getRideHeightMm()));
    }

    private void createSetupInteractive() {
        long carId = askLong("Car id", 1L);
        long engineerId = askLong("Engineer id", 1L);
        if (eof) {
            return;
        }
        CarSetup setup = defaultSetup();
        setup.setCarId(carId);
        setup.setEngineerId(engineerId);
        promptSetup(setup);
        if (eof) {
            return;
        }
        log.info("Saved setup: {}", service.changeCarConfiguration(carId, engineerId, setup));
    }

    private void updateSetupInteractive() {
        long id = askLong("Setup id", 1L);
        if (eof) {
            return;
        }
        CarSetup existing = service.getCarSetupById(id).orElse(null);
        if (existing == null) {
            log.warn("Car setup not found: id={}", id);
            return;
        }
        CarSetup updated = copySetup(existing);
        long engineerDefault = updated.getEngineerId() == null ? 1L : updated.getEngineerId();
        long engineerId = askLong("Engineer id", engineerDefault);
        updated.setEngineerId(engineerId);
        promptSetup(updated);
        if (eof) {
            return;
        }
        log.info("Updated setup: {}", service.updateCarSetup(id, updated));
    }

    private void deleteSetupInteractive() {
        long id = askLong("Setup id", 1L);
        if (eof || !confirm("Delete car setup id=" + id + "?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Car setup id={} deleted: {}", id, service.deleteCarSetup(id));
    }

    // ---------------------------------------------------------------------
    // Maintenance
    // ---------------------------------------------------------------------

    private void listMaintenance() {
        List<MaintenanceRecord> records = service.viewMaintenanceHistory(null);
        log.info("Maintenance records: {}", records.size());
        records.forEach(record -> log.info("{}", record));
    }

    private void listMaintenanceForCarInteractive() {
        long carId = askLong("Car id", 1L);
        if (eof) {
            return;
        }
        List<MaintenanceRecord> records = service.viewMaintenanceHistory(carId);
        log.info("Maintenance records for car id={}: {}", carId, records.size());
        records.forEach(record -> log.info("{}", record));
    }

    private void findMaintenance() {
        long id = askLong("Maintenance record id", 1L);
        if (eof) {
            return;
        }
        service.getMaintenanceRecordById(id).ifPresentOrElse(record -> log.info("{}", record),
                () -> log.warn("Maintenance record not found: id={}", id));
    }

    private void planMaintenanceInteractive() {
        long carId = askLong("Car id", 1L);
        String type = askText("Maintenance type", "Scheduled inspection", true);
        LocalDate scheduledDate = askDate("Scheduled date", LocalDate.now().plusDays(1), true);
        String description = askText("Work description", "Check brakes and suspension", false);
        if (eof) {
            return;
        }
        log.info("Planned: {}", service.planMaintenance(carId, type, scheduledDate, description));
    }

    private void performMaintenanceInteractive() {
        long recordId = askLong("Maintenance record id", 1L);
        long mechanicId = askLong("Mechanic id", 1L);
        LocalDate completedDate = askDate("Completed date", LocalDate.now(), true);
        String description = askText("Work description", "Performed scheduled maintenance", true);
        boolean alignment = askBoolean("Wheel alignment checked", false);
        double laborHours = askDouble("Labor hours", 2.0);
        double repairCost = askDouble("Repair cost", 0.0);
        if (eof) {
            return;
        }
        log.info("Performed: {}", service.performMaintenance(recordId, mechanicId,
                completedDate, description, alignment, laborHours, repairCost));
    }

    private void updateMaintenanceInteractive() {
        long id = askLong("Maintenance record id", 1L);
        if (eof) {
            return;
        }
        MaintenanceRecord existing = service.getMaintenanceRecordById(id).orElse(null);
        if (existing == null) {
            log.warn("Maintenance record not found: id={}", id);
            return;
        }
        String type = askText("Maintenance type", existing.getMaintenanceType(), true);
        LocalDate scheduledDate = askDate("Scheduled date", existing.getScheduledDate(), true);
        String description = askText("Work description", existing.getWorkDescription(), false);
        if (eof) {
            return;
        }
        log.info("Updated: {}", service.updateMaintenanceRecord(id, type, scheduledDate, description));
    }

    private void deleteMaintenanceInteractive() {
        long id = askLong("Maintenance record id", 1L);
        if (eof || !confirm("Delete maintenance record id=" + id + "?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Maintenance record id={} deleted: {}", id, service.deleteMaintenanceRecord(id));
    }

    // ---------------------------------------------------------------------
    // Races and entries
    // ---------------------------------------------------------------------

    private void listRaces() {
        List<Race> races = service.getAllRaces();
        log.info("Races: {}", races.size());
        races.forEach(race -> log.info("{}", race));
    }

    private void findRace() {
        long id = askLong("Race id", 1L);
        if (eof) {
            return;
        }
        service.getRaceById(id).ifPresentOrElse(race -> log.info("{}", race),
                () -> log.warn("Race not found: id={}", id));
    }

    private Race defaultRace() {
        Race race = new Race();
        race.setChampionshipName("Autosport Touring Championship");
        race.setRoundNumber(1);
        race.setName("New Grand Prix");
        race.setCountry("Russia");
        race.setTrackLocation("Rostov Raceway");
        race.setTrackLengthKm(4.2);
        race.setLapsCount(52);
        race.setRaceDate(LocalDate.now().plusDays(7));
        race.setTrackTempC(25.0);
        race.setMandatoryPitStops(1);
        return race;
    }

    private Race copyRace(Race source) {
        Race copy = new Race();
        copy.setId(source.getId());
        copy.setChampionshipName(source.getChampionshipName());
        copy.setRoundNumber(source.getRoundNumber());
        copy.setName(source.getName());
        copy.setCountry(source.getCountry());
        copy.setTrackLocation(source.getTrackLocation());
        copy.setTrackLengthKm(source.getTrackLengthKm());
        copy.setLapsCount(source.getLapsCount());
        copy.setRaceDate(source.getRaceDate());
        copy.setTrackTempC(source.getTrackTempC());
        copy.setMandatoryPitStops(source.getMandatoryPitStops());
        return copy;
    }

    private void promptRace(Race race) {
        race.setChampionshipName(askText("Championship name", race.getChampionshipName(), true));
        race.setRoundNumber(askInt("Round number", race.getRoundNumber()));
        race.setName(askText("Race name", race.getName(), true));
        race.setCountry(askText("Country", race.getCountry(), true));
        race.setTrackLocation(askText("Track location", race.getTrackLocation(), true));
        race.setTrackLengthKm(askDouble("Track length km", race.getTrackLengthKm()));
        race.setLapsCount(askInt("Laps count", race.getLapsCount()));
        race.setRaceDate(askDate("Race date", race.getRaceDate(), true));
        race.setTrackTempC(askDouble("Track temperature C", race.getTrackTempC()));
        race.setMandatoryPitStops(askInt("Mandatory pit stops", race.getMandatoryPitStops()));
    }

    private void createRaceInteractive() {
        Race race = defaultRace();
        promptRace(race);
        if (eof) {
            return;
        }
        log.info("Created: {}", service.createRace(race));
    }

    private void updateRaceInteractive() {
        long id = askLong("Race id", 1L);
        if (eof) {
            return;
        }
        Race existing = service.getRaceById(id).orElse(null);
        if (existing == null) {
            log.warn("Race not found: id={}", id);
            return;
        }
        Race updated = copyRace(existing);
        promptRace(updated);
        if (eof) {
            return;
        }
        log.info("Updated: {}", service.updateRace(id, updated));
    }

    private void deleteRaceInteractive() {
        long id = askLong("Race id", 1L);
        if (eof || !confirm("Delete race id=" + id + " and its entries?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Race id={} deleted: {}", id, service.deleteRace(id));
    }

    private void listAllEntries() {
        List<RaceEntry> entries = service.getAllRaceEntries();
        log.info("Race entries: {}", entries.size());
        entries.forEach(entry -> log.info("{}", entry));
    }

    private void listRaceEntriesForRaceInteractive() {
        long raceId = askLong("Race id", 1L);
        if (eof) {
            return;
        }
        List<RaceEntry> entries = service.getRaceEntries(raceId);
        log.info("Entries for race id={}: {}", raceId, entries.size());
        entries.forEach(entry -> log.info("{}", entry));
    }

    private void findEntry() {
        long id = askLong("Entry id", 1L);
        if (eof) {
            return;
        }
        service.getRaceEntryById(id).ifPresentOrElse(entry -> log.info("{}", entry),
                () -> log.warn("Race entry not found: id={}", id));
    }

    private void enterRaceInteractive() {
        long raceId = askLong("Race id", 1L);
        long driverId = askLong("Driver id", 1L);
        long carId = askLong("Car id", 1L);
        if (eof) {
            return;
        }
        log.info("Entered: {}", service.enterRace(raceId, driverId, carId));
    }

    private void recordRaceResultInteractive() {
        long raceId = askLong("Race id", 1L);
        long entryId = askLong("Entry id", 1L);
        boolean finished = askBoolean("Finished", true);
        int finishPosition = askInt("Finish position (0 for DNF)", finished ? 1 : 0);
        String bestLapTime = askText("Best lap time", "1:32.456", false);
        int pitStops = askInt("Pit stops count", 1);
        String dnfReason = null;
        if (!finished) {
            dnfReason = askText("DNF reason", "Mechanical failure", true);
        }
        if (eof) {
            return;
        }
        log.info("Result recorded: {}", service.recordRaceResult(raceId, entryId,
                finishPosition, bestLapTime, pitStops, finished, dnfReason));
    }

    private void updateEntryInteractive() {
        long id = askLong("Entry id", 1L);
        if (eof) {
            return;
        }
        RaceEntry existing = service.getRaceEntryById(id).orElse(null);
        if (existing == null) {
            log.warn("Race entry not found: id={}", id);
            return;
        }
        int gridPosition = askInt("Grid position", existing.getGridPosition());
        String bestLapTime = askText("Best lap time", existing.getBestLapTime(), false);
        int pitStops = askInt("Pit stops count", existing.getPitStopsCount());
        if (eof) {
            return;
        }
        log.info("Updated: {}", service.updateRaceEntry(id, gridPosition, bestLapTime, pitStops));
    }

    private void deleteEntryInteractive() {
        long id = askLong("Entry id", 1L);
        if (eof || !confirm("Delete race entry id=" + id + "?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Race entry id={} deleted: {}", id, service.deleteRaceEntry(id));
    }

    // ---------------------------------------------------------------------
    // Finance
    // ---------------------------------------------------------------------

    private void listAllTransactions() {
        List<FinancialTransaction> transactions = service.getAllFinancialTransactions();
        log.info("Financial transactions: {}", transactions.size());
        transactions.forEach(transaction -> log.info("{}", transaction));
    }

    private void listTransactionsForTeamInteractive() {
        long teamId = askLong("Team id", 1L);
        if (eof) {
            return;
        }
        List<FinancialTransaction> transactions = service.getTransactionsByTeam(teamId);
        log.info("Transactions for team id={}: {}", teamId, transactions.size());
        transactions.forEach(transaction -> log.info("{}", transaction));
    }

    private void findTransaction() {
        long id = askLong("Transaction id", 1L);
        if (eof) {
            return;
        }
        service.getFinancialTransactionById(id).ifPresentOrElse(transaction -> log.info("{}", transaction),
                () -> log.warn("Financial transaction not found: id={}", id));
    }

    private FinancialTransaction defaultTransaction() {
        FinancialTransaction transaction = new FinancialTransaction();
        transaction.setTransactionDate(LocalDate.now());
        transaction.setType(TransactionType.INCOME);
        transaction.setCategory(FinanceCategory.SPONSORSHIP);
        transaction.setAmount(10000.0);
        transaction.setCurrency("RUB");
        transaction.setInvoiceNumber(null);
        transaction.setDescription("Transaction");
        transaction.setSupplyOrderId(null);
        return transaction;
    }

    private FinancialTransaction copyTransaction(FinancialTransaction source) {
        FinancialTransaction copy = new FinancialTransaction();
        copy.setId(source.getId());
        copy.setTransactionDate(source.getTransactionDate());
        copy.setType(source.getType());
        copy.setCategory(source.getCategory());
        copy.setAmount(source.getAmount());
        copy.setCurrency(source.getCurrency());
        copy.setInvoiceNumber(source.getInvoiceNumber());
        copy.setDescription(source.getDescription());
        copy.setTeamId(source.getTeamId());
        copy.setSupplyOrderId(source.getSupplyOrderId());
        return copy;
    }

    private void promptTransaction(FinancialTransaction transaction) {
        transaction.setTransactionDate(askDate("Transaction date",
                transaction.getTransactionDate(), true));
        transaction.setType(askEnum("Transaction type", TransactionType.class,
                transaction.getType()));
        transaction.setCategory(askEnum("Finance category", FinanceCategory.class,
                transaction.getCategory()));
        transaction.setAmount(askDouble("Amount", transaction.getAmount()));
        transaction.setCurrency(askText("Currency", transaction.getCurrency(), true));
        transaction.setInvoiceNumber(askText("Invoice number",
                transaction.getInvoiceNumber(), false));
        transaction.setDescription(askText("Description", transaction.getDescription(), false));
        transaction.setSupplyOrderId(askOptionalLong("Supply order id",
                transaction.getSupplyOrderId()));
    }

    private void addTransactionInteractive() {
        long teamId = askLong("Team id", 1L);
        if (eof) {
            return;
        }
        FinancialTransaction transaction = defaultTransaction();
        promptTransaction(transaction);
        if (eof) {
            return;
        }
        log.info("Added: {}", service.addFinancialTransaction(teamId, transaction));
    }

    private void updateTransactionInteractive() {
        long id = askLong("Transaction id", 1L);
        if (eof) {
            return;
        }
        FinancialTransaction existing = service.getFinancialTransactionById(id).orElse(null);
        if (existing == null) {
            log.warn("Financial transaction not found: id={}", id);
            return;
        }
        FinancialTransaction updated = copyTransaction(existing);
        promptTransaction(updated);
        if (eof) {
            return;
        }
        log.info("Updated: {}", service.updateFinancialTransaction(id, updated));
    }

    private void deleteTransactionInteractive() {
        long id = askLong("Transaction id", 1L);
        if (eof || !confirm("Delete financial transaction id=" + id + "?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Financial transaction id={} deleted: {}",
                id, service.deleteFinancialTransaction(id));
    }

    // ---------------------------------------------------------------------
    // Suppliers, orders, logistics
    // ---------------------------------------------------------------------

    private void listSuppliers() {
        List<Supplier> suppliers = service.getAllSuppliers();
        log.info("Suppliers: {}", suppliers.size());
        suppliers.forEach(supplier -> log.info("{}", supplier));
    }

    private void findSupplier() {
        long id = askLong("Supplier id", 1L);
        if (eof) {
            return;
        }
        service.getSupplierById(id).ifPresentOrElse(supplier -> log.info("{}", supplier),
                () -> log.warn("Supplier not found: id={}", id));
    }

    private Supplier defaultSupplier() {
        Supplier supplier = new Supplier();
        supplier.setCompanyName(null);
        supplier.setSupplyCategory(SupplyCategory.TIRES);
        supplier.setContactPerson("Contact person");
        supplier.setPhone("+7-900-000-00-00");
        supplier.setEmail("supplier@example.com");
        supplier.setCountry("Russia");
        supplier.setContractNumber("SUP-001");
        return supplier;
    }

    private Supplier copySupplier(Supplier source) {
        Supplier copy = new Supplier();
        copy.setId(source.getId());
        copy.setCompanyName(source.getCompanyName());
        copy.setSupplyCategory(source.getSupplyCategory());
        copy.setContactPerson(source.getContactPerson());
        copy.setPhone(source.getPhone());
        copy.setEmail(source.getEmail());
        copy.setCountry(source.getCountry());
        copy.setContractNumber(source.getContractNumber());
        return copy;
    }

    private void promptSupplier(Supplier supplier) {
        supplier.setCompanyName(askText("Company name", supplier.getCompanyName(), true));
        supplier.setSupplyCategory(askEnum("Supply category", SupplyCategory.class,
                supplier.getSupplyCategory()));
        supplier.setContactPerson(askText("Contact person", supplier.getContactPerson(), false));
        supplier.setPhone(askText("Phone", supplier.getPhone(), false));
        supplier.setEmail(askText("Email", supplier.getEmail(), false));
        supplier.setCountry(askText("Country", supplier.getCountry(), false));
        supplier.setContractNumber(askText("Contract number", supplier.getContractNumber(), false));
    }

    private void addSupplierInteractive() {
        Supplier supplier = defaultSupplier();
        promptSupplier(supplier);
        if (eof) {
            return;
        }
        log.info("Added: {}", service.addSupplier(supplier));
    }

    private void updateSupplierInteractive() {
        long id = askLong("Supplier id", 1L);
        if (eof) {
            return;
        }
        Supplier existing = service.getSupplierById(id).orElse(null);
        if (existing == null) {
            log.warn("Supplier not found: id={}", id);
            return;
        }
        Supplier updated = copySupplier(existing);
        promptSupplier(updated);
        if (eof) {
            return;
        }
        log.info("Updated: {}", service.updateSupplier(id, updated));
    }

    private void deleteSupplierInteractive() {
        long id = askLong("Supplier id", 1L);
        if (eof || !confirm("Delete supplier id=" + id + " and its supply orders?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Supplier id={} deleted: {}", id, service.deleteSupplier(id));
    }

    private void listOrders() {
        List<SupplyOrder> orders = service.getAllSupplyOrders();
        log.info("Supply orders: {}", orders.size());
        orders.forEach(order -> log.info("{}", order));
    }

    private void findOrder() {
        long id = askLong("Supply order id", 1L);
        if (eof) {
            return;
        }
        service.getSupplyOrderById(id).ifPresentOrElse(order -> log.info("{}", order),
                () -> log.warn("Supply order not found: id={}", id));
    }

    private SupplyOrder defaultOrder() {
        SupplyOrder order = new SupplyOrder();
        order.setOrderNumber("ORD-" + System.currentTimeMillis());
        order.setCategory(SupplyCategory.TIRES);
        order.setOrderDate(LocalDate.now());
        order.setExpectedDeliveryDate(LocalDate.now().plusDays(7));
        order.setActualDeliveryDate(null);
        order.setItemDescription("Soft slick tire set");
        order.setQuantity(1);
        order.setUnitPrice(1000.0);
        order.setStatus(DeliveryStatus.PLANNED);
        return order;
    }

    private SupplyOrder copyOrder(SupplyOrder source) {
        SupplyOrder copy = new SupplyOrder();
        copy.setId(source.getId());
        copy.setOrderNumber(source.getOrderNumber());
        copy.setCategory(source.getCategory());
        copy.setOrderDate(source.getOrderDate());
        copy.setExpectedDeliveryDate(source.getExpectedDeliveryDate());
        copy.setActualDeliveryDate(source.getActualDeliveryDate());
        copy.setItemDescription(source.getItemDescription());
        copy.setQuantity(source.getQuantity());
        copy.setUnitPrice(source.getUnitPrice());
        copy.setStatus(source.getStatus());
        copy.setTeamId(source.getTeamId());
        copy.setSupplierId(source.getSupplierId());
        return copy;
    }

    private void promptOrder(SupplyOrder order) {
        order.setOrderNumber(askText("Order number", order.getOrderNumber(), true));
        order.setCategory(askEnum("Supply category", SupplyCategory.class, order.getCategory()));
        order.setOrderDate(askDate("Order date", order.getOrderDate(), true));
        order.setExpectedDeliveryDate(askDate("Expected delivery date",
                order.getExpectedDeliveryDate(), true));
        order.setActualDeliveryDate(askDate("Actual delivery date",
                order.getActualDeliveryDate(), false));
        order.setItemDescription(askText("Item description",
                order.getItemDescription(), false));
        order.setQuantity(askInt("Quantity", order.getQuantity()));
        order.setUnitPrice(askDouble("Unit price", order.getUnitPrice()));
        order.setStatus(askEnum("Delivery status", DeliveryStatus.class, order.getStatus()));
    }

    private void createOrderInteractive() {
        long teamId = askLong("Team id", 1L);
        long supplierId = askLong("Supplier id", 1L);
        if (eof) {
            return;
        }
        SupplyOrder order = defaultOrder();
        promptOrder(order);
        if (eof) {
            return;
        }
        log.info("Created: {}", service.createSupplyOrder(teamId, supplierId, order));
    }

    private void updateOrderInteractive() {
        long id = askLong("Supply order id", 1L);
        if (eof) {
            return;
        }
        SupplyOrder existing = service.getSupplyOrderById(id).orElse(null);
        if (existing == null) {
            log.warn("Supply order not found: id={}", id);
            return;
        }
        SupplyOrder updated = copyOrder(existing);
        promptOrder(updated);
        if (eof) {
            return;
        }
        log.info("Updated: {}", service.updateSupplyOrder(id, updated));
    }

    private void deleteOrderInteractive() {
        long id = askLong("Supply order id", 1L);
        if (eof || !confirm("Delete supply order id=" + id + "?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Supply order id={} deleted: {}", id, service.deleteSupplyOrder(id));
    }

    private void listTransports() {
        List<LogisticsTransport> transports = service.getAllLogisticsTransports();
        log.info("Logistics transports: {}", transports.size());
        transports.forEach(transport -> log.info("{}", transport));
    }

    private void findTransport() {
        long id = askLong("Transport id", 1L);
        if (eof) {
            return;
        }
        service.getLogisticsTransportById(id).ifPresentOrElse(transport -> log.info("{}", transport),
                () -> log.warn("Logistics transport not found: id={}", id));
    }

    private LogisticsTransport defaultTransport() {
        LogisticsTransport transport = new LogisticsTransport();
        transport.setTransportType(TransportType.CAR_TRANSPORTER_TRUCK);
        transport.setDepartureLocation("Rostov-on-Don");
        transport.setDestinationLocation("Moscow");
        transport.setDepartureDate(LocalDate.now());
        transport.setArrivalDate(LocalDate.now().plusDays(1));
        transport.setCargoDescription("Race cars and equipment");
        transport.setPassengersCount(5);
        transport.setStatus(DeliveryStatus.PLANNED);
        return transport;
    }

    private LogisticsTransport copyTransport(LogisticsTransport source) {
        LogisticsTransport copy = new LogisticsTransport();
        copy.setId(source.getId());
        copy.setTransportType(source.getTransportType());
        copy.setDepartureLocation(source.getDepartureLocation());
        copy.setDestinationLocation(source.getDestinationLocation());
        copy.setDepartureDate(source.getDepartureDate());
        copy.setArrivalDate(source.getArrivalDate());
        copy.setCargoDescription(source.getCargoDescription());
        copy.setPassengersCount(source.getPassengersCount());
        copy.setStatus(source.getStatus());
        copy.setTeamId(source.getTeamId());
        copy.setRaceId(source.getRaceId());
        return copy;
    }

    private void promptTransport(LogisticsTransport transport) {
        transport.setTransportType(askEnum("Transport type", TransportType.class,
                transport.getTransportType()));
        transport.setDepartureLocation(askText("Departure location",
                transport.getDepartureLocation(), true));
        transport.setDestinationLocation(askText("Destination location",
                transport.getDestinationLocation(), true));
        transport.setDepartureDate(askDate("Departure date",
                transport.getDepartureDate(), true));
        transport.setArrivalDate(askDate("Arrival date", transport.getArrivalDate(), false));
        transport.setCargoDescription(askText("Cargo description",
                transport.getCargoDescription(), false));
        transport.setPassengersCount(askInt("Passengers count", transport.getPassengersCount()));
        transport.setStatus(askEnum("Delivery status", DeliveryStatus.class, transport.getStatus()));
    }

    private void addTransportInteractive() {
        long teamId = askLong("Team id", 1L);
        Long raceId = askOptionalLong("Race id", null);
        if (eof) {
            return;
        }
        LogisticsTransport transport = defaultTransport();
        promptTransport(transport);
        if (eof) {
            return;
        }
        log.info("Added: {}", service.addLogisticsTransport(teamId, raceId, transport));
    }

    private void updateTransportInteractive() {
        long id = askLong("Transport id", 1L);
        if (eof) {
            return;
        }
        LogisticsTransport existing = service.getLogisticsTransportById(id).orElse(null);
        if (existing == null) {
            log.warn("Logistics transport not found: id={}", id);
            return;
        }
        LogisticsTransport updated = copyTransport(existing);
        promptTransport(updated);
        if (eof) {
            return;
        }
        log.info("Updated: {}", service.updateLogisticsTransport(id, updated));
    }

    private void deleteTransportInteractive() {
        long id = askLong("Transport id", 1L);
        if (eof || !confirm("Delete logistics transport id=" + id + "?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Logistics transport id={} deleted: {}",
                id, service.deleteLogisticsTransport(id));
    }

    // ---------------------------------------------------------------------
    // Tires
    // ---------------------------------------------------------------------

    private void listTireSets() {
        List<TireSet> tireSets = service.getAllTireSets();
        log.info("Tire sets: {}", tireSets.size());
        tireSets.forEach(tireSet -> log.info("{}", tireSet));
    }

    private void findTireSet() {
        long id = askLong("Tire set id", 1L);
        if (eof) {
            return;
        }
        service.getTireSetById(id).ifPresentOrElse(tireSet -> log.info("{}", tireSet),
                () -> log.warn("Tire set not found: id={}", id));
    }

    private TireSet defaultTireSet() {
        TireSet tireSet = new TireSet();
        tireSet.setSetCode("TS-" + System.currentTimeMillis());
        tireSet.setCompound(TireCompound.SOFT);
        tireSet.setReceivedDate(LocalDate.now());
        tireSet.setWearPercent(0.0);
        tireSet.setTreadDepthMm(7.0);
        tireSet.setHeatCyclesCount(0);
        tireSet.setTotalMileageKm(0.0);
        tireSet.setStatus(TireSetStatus.NEW);
        return tireSet;
    }

    private TireSet copyTireSet(TireSet source) {
        TireSet copy = new TireSet();
        copy.setId(source.getId());
        copy.setSetCode(source.getSetCode());
        copy.setCompound(source.getCompound());
        copy.setReceivedDate(source.getReceivedDate());
        copy.setWearPercent(source.getWearPercent());
        copy.setTreadDepthMm(source.getTreadDepthMm());
        copy.setHeatCyclesCount(source.getHeatCyclesCount());
        copy.setTotalMileageKm(source.getTotalMileageKm());
        copy.setStatus(source.getStatus());
        copy.setCarId(source.getCarId());
        copy.setSupplyOrderId(source.getSupplyOrderId());
        copy.setMaintenanceRecordIds(source.getMaintenanceRecordIds() == null
                ? null : new ArrayList<>(source.getMaintenanceRecordIds()));
        return copy;
    }

    private void promptTireSet(TireSet tireSet) {
        tireSet.setSetCode(askText("Set code", tireSet.getSetCode(), true));
        tireSet.setCompound(askEnum("Tire compound", TireCompound.class, tireSet.getCompound()));
        tireSet.setReceivedDate(askDate("Received date", tireSet.getReceivedDate(), true));
        tireSet.setWearPercent(askDouble("Wear percent", tireSet.getWearPercent()));
        tireSet.setTreadDepthMm(askDouble("Tread depth mm", tireSet.getTreadDepthMm()));
        tireSet.setHeatCyclesCount(askInt("Heat cycles count", tireSet.getHeatCyclesCount()));
        tireSet.setTotalMileageKm(askDouble("Total mileage km", tireSet.getTotalMileageKm()));
        tireSet.setStatus(askEnum("Tire set status", TireSetStatus.class, tireSet.getStatus()));
        tireSet.setCarId(askOptionalLong("Car id", tireSet.getCarId()));
    }

    private void addTireSetInteractive() {
        Long supplyOrderId = askOptionalLong("Supply order id", null);
        if (eof) {
            return;
        }
        TireSet tireSet = defaultTireSet();
        promptTireSet(tireSet);
        if (eof) {
            return;
        }
        log.info("Added: {}", service.addTireSet(supplyOrderId, tireSet));
    }

    private void updateTireSetInteractive() {
        long id = askLong("Tire set id", 1L);
        if (eof) {
            return;
        }
        TireSet existing = service.getTireSetById(id).orElse(null);
        if (existing == null) {
            log.warn("Tire set not found: id={}", id);
            return;
        }
        TireSet updated = copyTireSet(existing);
        promptTireSet(updated);
        if (eof) {
            return;
        }
        log.info("Updated: {}", service.updateTireSet(id, updated));
    }

    private void assignTireSetInteractive() {
        long tireSetId = askLong("Tire set id", 1L);
        long carId = askLong("Car id", 1L);
        if (eof) {
            return;
        }
        log.info("Assigned: {}", service.assignTireSetToCar(tireSetId, carId));
    }

    private void deleteTireSetInteractive() {
        long id = askLong("Tire set id", 1L);
        if (eof || !confirm("Delete tire set id=" + id + " and its usages?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Tire set id={} deleted: {}", id, service.deleteTireSet(id));
    }

    private void listAllTireUsages() {
        List<TireUsageRecord> usages = service.getAllTireUsages();
        log.info("Tire usages: {}", usages.size());
        usages.forEach(usage -> log.info("{}", usage));
    }

    private void listTireUsagesForSetInteractive() {
        long tireSetId = askLong("Tire set id", 1L);
        if (eof) {
            return;
        }
        List<TireUsageRecord> usages = service.getTireUsages(tireSetId);
        log.info("Usages for tire set id={}: {}", tireSetId, usages.size());
        usages.forEach(usage -> log.info("{}", usage));
    }

    private void findTireUsage() {
        long id = askLong("Usage id", 1L);
        if (eof) {
            return;
        }
        service.getTireUsageById(id).ifPresentOrElse(usage -> log.info("{}", usage),
                () -> log.warn("Tire usage not found: id={}", id));
    }

    private TireUsageRecord defaultTireUsage() {
        TireUsageRecord usage = new TireUsageRecord();
        usage.setSessionType(SessionType.RACE);
        usage.setUsageDate(LocalDate.now());
        usage.setStintOrder(1);
        usage.setLapsCompleted(10);
        usage.setDistanceKm(42.0);
        usage.setWearBeforePercent(0.0);
        usage.setWearAfterPercent(10.0);
        usage.setHeatCyclesAdded(1);
        usage.setAvgTrackTempC(25.0);
        return usage;
    }

    private TireUsageRecord copyTireUsage(TireUsageRecord source) {
        TireUsageRecord copy = new TireUsageRecord();
        copy.setId(source.getId());
        copy.setSessionType(source.getSessionType());
        copy.setUsageDate(source.getUsageDate());
        copy.setStintOrder(source.getStintOrder());
        copy.setLapsCompleted(source.getLapsCompleted());
        copy.setDistanceKm(source.getDistanceKm());
        copy.setWearBeforePercent(source.getWearBeforePercent());
        copy.setWearAfterPercent(source.getWearAfterPercent());
        copy.setHeatCyclesAdded(source.getHeatCyclesAdded());
        copy.setAvgTrackTempC(source.getAvgTrackTempC());
        copy.setTireSetId(source.getTireSetId());
        copy.setRaceEntryId(source.getRaceEntryId());
        return copy;
    }

    private void promptTireUsage(TireUsageRecord usage) {
        usage.setSessionType(askEnum("Session type", SessionType.class, usage.getSessionType()));
        usage.setUsageDate(askDate("Usage date", usage.getUsageDate(), true));
        usage.setStintOrder(askInt("Stint order", usage.getStintOrder()));
        usage.setLapsCompleted(askInt("Laps completed", usage.getLapsCompleted()));
        usage.setDistanceKm(askDouble("Distance km", usage.getDistanceKm()));
        usage.setWearBeforePercent(askDouble("Wear before percent",
                usage.getWearBeforePercent()));
        usage.setWearAfterPercent(askDouble("Wear after percent",
                usage.getWearAfterPercent()));
        usage.setHeatCyclesAdded(askInt("Heat cycles added", usage.getHeatCyclesAdded()));
        usage.setAvgTrackTempC(askDouble("Average track temperature C",
                usage.getAvgTrackTempC()));
        usage.setRaceEntryId(askOptionalLong("Race entry id", usage.getRaceEntryId()));
    }

    private void recordTireUsageInteractive() {
        long tireSetId = askLong("Tire set id", 1L);
        if (eof) {
            return;
        }
        TireUsageRecord usage = defaultTireUsage();
        promptTireUsage(usage);
        if (eof) {
            return;
        }
        log.info("Recorded: {}", service.recordTireUsage(tireSetId, usage.getRaceEntryId(), usage));
    }

    private void updateTireUsageInteractive() {
        long id = askLong("Usage id", 1L);
        if (eof) {
            return;
        }
        TireUsageRecord existing = service.getTireUsageById(id).orElse(null);
        if (existing == null) {
            log.warn("Tire usage not found: id={}", id);
            return;
        }
        TireUsageRecord updated = copyTireUsage(existing);
        promptTireUsage(updated);
        if (eof) {
            return;
        }
        log.info("Updated: {}", service.updateTireUsage(id, updated));
    }

    private void deleteTireUsageInteractive() {
        long id = askLong("Usage id", 1L);
        if (eof || !confirm("Delete tire usage id=" + id + "?")) {
            log.info("Cancelled");
            return;
        }
        log.info("Tire usage id={} deleted: {}", id, service.deleteTireUsage(id));
    }

    // ---------------------------------------------------------------------
    // Analytics
    // ---------------------------------------------------------------------

    private void driverPerformanceReportInteractive() {
        long driverId = askLong("Driver id", 1L);
        if (eof) {
            return;
        }
        log.info("Driver report: {}", service.buildDriverPerformanceReport(driverId));
    }

    private void carCostsInteractive() {
        long carId = askLong("Car id", 1L);
        if (eof) {
            return;
        }
        log.info("Total car costs: {}", service.calculateTotalCarCosts(carId));
    }

    private void pointsInteractive() {
        int position = askInt("Finish position", 1);
        if (eof) {
            return;
        }
        log.info("Points for finish position {}: {}", position, service.calculatePoints(position));
    }

    // ---------------------------------------------------------------------
    // Menu loop and input helpers
    // ---------------------------------------------------------------------

    private boolean runLoop(String menuText, Map<String, MenuAction> actions) {
        log.info("{}{}{}", System.lineSeparator(), menuText, System.lineSeparator());
        while (!eof) {
            String choice = readLine("Select item: ");
            if (choice == null) {
                return false;
            }
            if (choice.isEmpty()) {
                continue;
            }
            if ("0".equals(choice) || "back".equalsIgnoreCase(choice)
                    || "exit".equalsIgnoreCase(choice)) {
                return true;
            }
            MenuAction action = actions.get(choice.toLowerCase());
            if (action == null) {
                log.warn("Unknown menu item: {}", choice);
            } else {
                try {
                    action.execute();
                } catch (RuntimeException ex) {
                    log.error("Action failed: {}", ex.getMessage(), ex);
                }
            }
            if (eof) {
                return false;
            }
            log.info("{}{}{}", System.lineSeparator(), menuText, System.lineSeparator());
        }
        return false;
    }

    private String readLine(String prompt) {
        log.info("{}", prompt);
        try {
            String line = reader.readLine();
            if (line == null) {
                eof = true;
                return null;
            }
            return line.trim();
        } catch (IOException ex) {
            eof = true;
            log.error("Failed to read console input: {}", ex.getMessage(), ex);
            return null;
        }
    }

    private String askText(String label, String current, boolean required) {
        while (true) {
            String shown = current == null || current.isBlank() ? "" : " [" + current + "]";
            String value = readLine(label + shown + ": ");
            if (eof) {
                return current;
            }
            if (value == null || value.isEmpty()) {
                if (!required || (current != null && !current.isBlank())) {
                    return current;
                }
                log.warn("Value '{}' is required", label);
                continue;
            }
            if ("-".equals(value) && !required) {
                return null;
            }
            return value;
        }
    }

    private long askLong(String label, long current) {
        while (true) {
            String value = readLine(label + " [" + current + "]: ");
            if (eof) {
                return current;
            }
            if (value == null || value.isEmpty()) {
                return current;
            }
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException ex) {
                log.warn("Invalid integer: {}", value);
            }
        }
    }

    private Long askOptionalLong(String label, Long current) {
        while (true) {
            String shown = current == null ? "none" : current.toString();
            String value = readLine(label + " [" + shown + "] (number or '-'): ");
            if (eof) {
                return current;
            }
            if (value == null || value.isEmpty()) {
                return current;
            }
            if ("-".equals(value) || "none".equalsIgnoreCase(value)) {
                return null;
            }
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException ex) {
                log.warn("Invalid integer: {}", value);
            }
        }
    }

    private int askInt(String label, int current) {
        while (true) {
            String value = readLine(label + " [" + current + "]: ");
            if (eof) {
                return current;
            }
            if (value == null || value.isEmpty()) {
                return current;
            }
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException ex) {
                log.warn("Invalid integer: {}", value);
            }
        }
    }

    private double askDouble(String label, double current) {
        while (true) {
            String value = readLine(label + " [" + current + "]: ");
            if (eof) {
                return current;
            }
            if (value == null || value.isEmpty()) {
                return current;
            }
            try {
                return Double.parseDouble(value.replace(',', '.'));
            } catch (NumberFormatException ex) {
                log.warn("Invalid number: {}", value);
            }
        }
    }

    private LocalDate askDate(String label, LocalDate current, boolean required) {
        while (true) {
            String shown = current == null ? (required ? "required" : "none") : current.toString();
            String value = readLine(label + " (yyyy-MM-dd) [" + shown + "]: ");
            if (eof) {
                return current;
            }
            if (value == null || value.isEmpty()) {
                if (current != null) {
                    return current;
                }
                if (!required) {
                    return null;
                }
                log.warn("Date '{}' is required", label);
                continue;
            }
            if ("-".equals(value) || "none".equalsIgnoreCase(value)) {
                if (!required) {
                    return null;
                }
                log.warn("Date '{}' is required", label);
                continue;
            }
            if ("today".equalsIgnoreCase(value)) {
                return LocalDate.now();
            }
            try {
                return LocalDate.parse(value);
            } catch (RuntimeException ex) {
                log.warn("Invalid date '{}' (expected yyyy-MM-dd)", value);
            }
        }
    }

    private boolean askBoolean(String label, boolean current) {
        String value = readLine(label + " (true/false) [" + current + "]: ");
        if (eof || value == null || value.isEmpty()) {
            return current;
        }
        if ("true".equalsIgnoreCase(value) || "y".equalsIgnoreCase(value)
                || "yes".equalsIgnoreCase(value) || "1".equals(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value) || "n".equalsIgnoreCase(value)
                || "no".equalsIgnoreCase(value) || "0".equals(value)) {
            return false;
        }
        log.warn("Invalid boolean '{}', keeping {}", value, current);
        return current;
    }

    private <E extends Enum<E>> E askEnum(String label, Class<E> enumClass, E current) {
        E[] values = enumClass.getEnumConstants();
        StringBuilder options = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                options.append(", ");
            }
            options.append(i + 1).append('=').append(values[i].name());
        }
        while (true) {
            String shown = current == null ? "" : " [" + current.name() + "]";
            String value = readLine(label + shown + " (" + options + "): ");
            if (eof) {
                return current;
            }
            if (value == null || value.isEmpty()) {
                if (current != null) {
                    return current;
                }
                log.warn("Value '{}' is required", label);
                continue;
            }
            try {
                int index = Integer.parseInt(value);
                if (index >= 1 && index <= values.length) {
                    return values[index - 1];
                }
            } catch (NumberFormatException ignored) {
                // try enum name below
            }
            for (E constant : values) {
                if (constant.name().equalsIgnoreCase(value)) {
                    return constant;
                }
            }
            log.warn("Invalid choice: {}", value);
        }
    }

    private boolean confirm(String message) {
        String value = readLine(message + " Type YES to confirm: ");
        return value != null && "YES".equalsIgnoreCase(value);
    }

    @FunctionalInterface
    private interface MenuAction {
        void execute();
    }
}
