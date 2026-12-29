package ru.sfedu.autosport.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.Constants;
import ru.sfedu.autosport.exception.AutosportException;
import ru.sfedu.autosport.exception.EntityNotFoundException;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.history.HistoryContent;
import ru.sfedu.autosport.history.HistoryRepository;
import ru.sfedu.autosport.history.HistoryService;
import ru.sfedu.autosport.history.HistoryStatus;
import ru.sfedu.autosport.model.finance.FinanceCategory;
import ru.sfedu.autosport.model.finance.FinancialTransaction;
import ru.sfedu.autosport.model.finance.TransactionType;
import ru.sfedu.autosport.model.fleet.Car;
import ru.sfedu.autosport.model.fleet.CarRole;
import ru.sfedu.autosport.model.fleet.CarSetup;
import ru.sfedu.autosport.model.fleet.CarStatus;
import ru.sfedu.autosport.model.fleet.MaintenanceRecord;
import ru.sfedu.autosport.model.fleet.MaintenanceStatus;
import ru.sfedu.autosport.model.fleet.TireSet;
import ru.sfedu.autosport.model.fleet.TireSetStatus;
import ru.sfedu.autosport.model.fleet.TireUsageRecord;
import ru.sfedu.autosport.model.logistics.DeliveryStatus;
import ru.sfedu.autosport.model.logistics.LogisticsTransport;
import ru.sfedu.autosport.model.logistics.Supplier;
import ru.sfedu.autosport.model.logistics.SupplyOrder;
import ru.sfedu.autosport.model.racing.Race;
import ru.sfedu.autosport.model.racing.RaceEntry;
import ru.sfedu.autosport.model.team.Driver;
import ru.sfedu.autosport.model.team.Engineer;
import ru.sfedu.autosport.model.team.Mechanic;
import ru.sfedu.autosport.model.team.Team;
import ru.sfedu.autosport.model.team.TeamMember;
import ru.sfedu.autosport.provider.jdbc.AutosportDatabase;

/**
 * In-memory implementation of the Autosport business logic (use cases from the UML diagram).
 * The service validates business rules, keeps entity relations consistent and logs every operation.
 */
public class AutosportService {

    private static final Logger log = LogManager.getLogger(AutosportService.class);
    private static final int[] POINTS_BY_POSITION = {25, 18, 15, 12, 10, 8, 6, 4, 2, 1};
    private static final String EMAIL_PATTERN = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";

    private final AtomicLong idGenerator = new AtomicLong(0);
    private final HistoryService historyService;
    private final AutosportDatabase database;
    private volatile boolean historyEnabled;
    private final Map<Long, Team> teams = new LinkedHashMap<>();
    private final Map<Long, TeamMember> members = new LinkedHashMap<>();
    private final Map<Long, Car> cars = new LinkedHashMap<>();
    private final Map<Long, CarSetup> carSetups = new LinkedHashMap<>();
    private final Map<Long, MaintenanceRecord> maintenanceRecords = new LinkedHashMap<>();
    private final Map<Long, TireSet> tireSets = new LinkedHashMap<>();
    private final Map<Long, TireUsageRecord> tireUsageRecords = new LinkedHashMap<>();
    private final Map<Long, Race> races = new LinkedHashMap<>();
    private final Map<Long, RaceEntry> raceEntries = new LinkedHashMap<>();
    private final Map<Long, FinancialTransaction> financialTransactions = new LinkedHashMap<>();
    private final Map<Long, Supplier> suppliers = new LinkedHashMap<>();
    private final Map<Long, SupplyOrder> supplyOrders = new LinkedHashMap<>();
    private final Map<Long, LogisticsTransport> logisticsTransports = new LinkedHashMap<>();
    private final Map<Long, Double> repairCostsByCar = new LinkedHashMap<>();

    /**
     * Creates a service without history persistence.
     */
    public AutosportService() {
        this((HistoryRepository) null, null);
    }

    /**
     * Creates a service that records object state changes to the supplied history repository.
     * History persistence errors are logged and do not interrupt business operations.
     *
     * @param historyRepository MongoDB-backed history repository, may be {@code null} to disable history
     */
    public AutosportService(HistoryRepository historyRepository) {
        this(historyRepository, null);
    }

    /**
     * Creates a service backed by the relational H2 database and optional history repository.
     * All mutating business operations are persisted through the JDBC providers.
     *
     * @param historyRepository MongoDB-backed history repository, may be {@code null}
     * @param database          relational H2 database facade, may be {@code null} to keep data in memory only
     */
    public AutosportService(HistoryRepository historyRepository, AutosportDatabase database) {
        this.historyService = historyRepository == null ? null : new HistoryService(historyRepository);
        this.historyEnabled = historyService != null;
        this.database = database;
        if (database != null) {
            loadFromDatabase();
        }
    }

    /**
     * Restores previously persisted rows from the H2 database into the in-memory state
     * and advances the identifier generator past the maximum stored identifier.
     */
    private void loadFromDatabase() {
        teams.putAll(indexById(database.getTeamProvider().getAllRecords(), Team::getId));
        members.putAll(indexById(database.getTeamMemberProvider().getAllRecords(), TeamMember::getId));
        cars.putAll(indexById(database.getCarProvider().getAllRecords(), Car::getId));
        carSetups.putAll(indexById(database.getCarSetupProvider().getAllRecords(), CarSetup::getId));
        maintenanceRecords.putAll(indexById(database.getMaintenanceRecordProvider().getAllRecords(),
                MaintenanceRecord::getId));
        tireSets.putAll(indexById(database.getTireSetProvider().getAllRecords(), TireSet::getId));
        tireUsageRecords.putAll(indexById(database.getTireUsageRecordProvider().getAllRecords(),
                TireUsageRecord::getId));
        races.putAll(indexById(database.getRaceProvider().getAllRecords(), Race::getId));
        raceEntries.putAll(indexById(database.getRaceEntryProvider().getAllRecords(), RaceEntry::getId));
        financialTransactions.putAll(indexById(database.getFinancialTransactionProvider().getAllRecords(),
                FinancialTransaction::getId));
        suppliers.putAll(indexById(database.getSupplierProvider().getAllRecords(), Supplier::getId));
        supplyOrders.putAll(indexById(database.getSupplyOrderProvider().getAllRecords(), SupplyOrder::getId));
        logisticsTransports.putAll(indexById(database.getLogisticsTransportProvider().getAllRecords(),
                LogisticsTransport::getId));
        long maxId = 0L;
        for (Map<Long, ?> map : List.of(teams, members, cars, carSetups, maintenanceRecords, tireSets,
                tireUsageRecords, races, raceEntries, financialTransactions, suppliers, supplyOrders,
                logisticsTransports)) {
            for (Long id : map.keySet()) {
                if (id != null && id > maxId) {
                    maxId = id;
                }
            }
        }
        idGenerator.set(maxId);
        log.info("loadFromDatabase[1]: restored teams={}, members={}, cars={}, races={}, suppliers={}",
                teams.size(), members.size(), cars.size(), races.size(), suppliers.size());
    }

    private static <E> Map<Long, E> indexById(List<E> records, java.util.function.Function<E, Long> idExtractor) {
        Map<Long, E> result = new LinkedHashMap<>();
        for (E record : records) {
            Long id = idExtractor.apply(record);
            if (id != null) {
                result.put(id, record);
            }
        }
        return result;
    }

    /**
     * Returns the relational database facade when persistence is enabled.
     *
     * @return optional database facade
     */
    public Optional<AutosportDatabase> getDatabase() {
        return Optional.ofNullable(database);
    }

    private void persist(String marker, Runnable action) {
        if (database == null) {
            return;
        }
        try {
            action.run();
        } catch (RuntimeException ex) {
            log.error("{}: database persistence failed: {}", marker, ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Returns the history service when history recording is configured.
     *
     * @return optional history service
     */
    public Optional<HistoryService> getHistoryService() {
        return Optional.ofNullable(historyService);
    }

    /**
     * Reports whether history recording is configured and has not been disabled after a storage failure.
     *
     * @return {@code true} when history records are being persisted
     */
    public boolean isHistoryEnabled() {
        return historyEnabled;
    }

    private long nextId() {
        return idGenerator.incrementAndGet();
    }

    private void recordHistory(String methodName, Object entity) {
        recordHistory(methodName, entity, HistoryStatus.SUCCESS);
    }

    private void recordHistory(String methodName, Object entity, HistoryStatus status) {
        if (historyService == null || !historyEnabled) {
            log.debug("recordHistory[0]: history disabled for method={}", methodName);
            return;
        }
        try {
            HistoryContent saved = historyService.record(methodName, entity, status);
            log.debug("recordHistory[1]: saved {} history id={} for {}.{}",
                    status, saved.getId(), saved.getClassName(), methodName);
        } catch (RuntimeException ex) {
            historyEnabled = false;
            log.error("recordHistory[err]: history recording disabled after failure for {}.{}: {}",
                    status, methodName, ex.getMessage(), ex);
        }
    }

    // ---------------------------------------------------------------------
    // Team and team members
    // ---------------------------------------------------------------------

    /**
     * Registers a new team in the system.
     *
     * @param team team to register
     * @return saved team with generated identifier
     */
    public Team createTeam(Team team) {
        log.debug("createTeam[0]: creating team={}", team);
        try {
            validateTeam(team);
            if (team.getBaseCurrency() == null || team.getBaseCurrency().isBlank()) {
                team.setBaseCurrency(Constants.DEFAULT_APP_CURRENCY);
            }
            if (team.getSeasonBudgetLimit() <= 0) {
                team.setSeasonBudgetLimit(Constants.DEFAULT_TEAM_BUDGET_LIMIT);
            }
            if (team.getChampionshipCategory() == null || team.getChampionshipCategory().isBlank()) {
                team.setChampionshipCategory(Constants.DEFAULT_TEAM_CATEGORY);
            }
            team.setId(nextId());
            team.setCurrentBalance(0.0);
            teams.put(team.getId(), team);
            persist("createTeam[db]", () -> database.getTeamProvider().saveRecord(team));
            log.info("createTeam[1]: team '{}' registered with id={}", team.getName(), team.getId());
            recordHistory("createTeam", team);
            return team;
        } catch (RuntimeException ex) {
            recordHistory("createTeam", team, HistoryStatus.FAULT);
            throw logAndRethrow("createTeam[err]", ex);
        }
    }

    /**
     * Finds a team by identifier.
     *
     * @param id team identifier
     * @return optional team
     */
    public Optional<Team> getTeamById(long id) {
        Optional<Team> result = Optional.ofNullable(teams.get(id));
        log.debug("getTeamById[0]: id={}, found={}", id, result.isPresent());
        return result;
    }

    /**
     * Returns all registered teams.
     *
     * @return immutable list of teams
     */
    public List<Team> getAllTeams() {
        log.debug("getAllTeams[0]: returning {} teams", teams.size());
        return List.copyOf(teams.values());
    }

    /**
     * Updates mutable attributes of an existing team while preserving its identifier and balance.
     *
     * @param teamId      team identifier
     * @param updatedData new team data
     * @return updated team
     */
    public Team updateTeam(long teamId, Team updatedData) {
        log.debug("updateTeam[0]: teamId={}", teamId);
        try {
            Team existing = requireTeam(teamId);
            if (updatedData == null) {
                throw new ValidationException("Updated team must not be null");
            }
            validateTeam(updatedData);
            updatedData.setId(existing.getId());
            updatedData.setCurrentBalance(existing.getCurrentBalance());
            if (updatedData.getBaseCurrency() == null || updatedData.getBaseCurrency().isBlank()) {
                updatedData.setBaseCurrency(existing.getBaseCurrency());
            }
            if (updatedData.getSeasonBudgetLimit() <= 0) {
                updatedData.setSeasonBudgetLimit(existing.getSeasonBudgetLimit());
            }
            if (updatedData.getChampionshipCategory() == null
                    || updatedData.getChampionshipCategory().isBlank()) {
                updatedData.setChampionshipCategory(existing.getChampionshipCategory());
            }
            teams.put(teamId, updatedData);
            persist("updateTeam[db]", () -> database.getTeamProvider().saveRecord(updatedData));
            log.info("updateTeam[1]: team id={} updated", teamId);
            recordHistory("updateTeam", updatedData);
            return updatedData;
        } catch (RuntimeException ex) {
            recordHistory("updateTeam", updatedData, HistoryStatus.FAULT);
            throw logAndRethrow("updateTeam[err]", ex);
        }
    }

    /**
     * Deletes a team and cascades dependent records in memory and in the database:
     * team members, race entries of those members, supply orders, financial transactions
     * and logistics transports are removed; cars are detached from the team.
     *
     * @param teamId team identifier
     * @return {@code true} when the team was deleted
     */
    public boolean deleteTeam(long teamId) {
        log.debug("deleteTeam[0]: teamId={}", teamId);
        Team target = teams.get(teamId);
        try {
            Team existing = requireTeam(teamId);
            Set<Long> memberIds = members.values().stream()
                    .filter(member -> Objects.equals(member.getTeamId(), teamId))
                    .map(TeamMember::getId)
                    .collect(Collectors.toSet());
            List<RaceEntry> teamEntries = raceEntries.values().stream()
                    .filter(entry -> memberIds.contains(entry.getDriverId()))
                    .collect(Collectors.toList());
            for (RaceEntry entry : teamEntries) {
                reverseRaceEntryStats(entry);
                raceEntries.remove(entry.getId());
                tireUsageRecords.values().forEach(usage -> {
                    if (Objects.equals(usage.getRaceEntryId(), entry.getId())) {
                        usage.setRaceEntryId(null);
                    }
                });
            }
            carSetups.values().forEach(setup -> {
                if (memberIds.contains(setup.getEngineerId())) {
                    setup.setEngineerId(null);
                }
            });
            maintenanceRecords.values().forEach(record -> {
                if (memberIds.contains(record.getMechanicId())) {
                    record.setMechanicId(null);
                }
            });
            members.keySet().removeAll(memberIds);

            Set<Long> orderIds = supplyOrders.values().stream()
                    .filter(order -> Objects.equals(order.getTeamId(), teamId))
                    .map(SupplyOrder::getId)
                    .collect(Collectors.toSet());
            financialTransactions.values().forEach(transaction -> {
                if (orderIds.contains(transaction.getSupplyOrderId())) {
                    transaction.setSupplyOrderId(null);
                }
            });
            tireSets.values().forEach(tireSet -> {
                if (orderIds.contains(tireSet.getSupplyOrderId())) {
                    tireSet.setSupplyOrderId(null);
                }
            });
            supplyOrders.keySet().removeAll(orderIds);
            financialTransactions.entrySet().removeIf(
                    entry -> Objects.equals(entry.getValue().getTeamId(), teamId));
            logisticsTransports.entrySet().removeIf(
                    entry -> Objects.equals(entry.getValue().getTeamId(), teamId));
            cars.values().forEach(car -> {
                if (Objects.equals(car.getTeamId(), teamId)) {
                    car.setTeamId(null);
                }
            });
            teams.remove(teamId);
            persist("deleteTeam[db]", () -> database.getTeamProvider().deleteRecord(teamId));
            log.info("deleteTeam[1]: team id={} deleted", teamId);
            recordHistory("deleteTeam", existing);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("deleteTeam", target, HistoryStatus.FAULT);
            throw logAndRethrow("deleteTeam[err]", ex);
        }
    }

    /**
     * Registers a team member and links the member to the specified team.
     *
     * @param teamId team identifier
     * @param member member to register
     * @param <T>    concrete member type
     * @return saved member with generated identifier
     */
    public <T extends TeamMember> T registerTeamMember(long teamId, T member) {
        log.debug("registerTeamMember[0]: teamId={}, member={}", teamId, member);
        try {
            Team team = requireTeam(teamId);
            validateMember(member);
            boolean emailExists = members.values().stream()
                    .anyMatch(existing -> existing.getEmail() != null
                            && existing.getEmail().equalsIgnoreCase(member.getEmail()));
            if (emailExists) {
                throw new ValidationException("Team member with email already exists: " + member.getEmail());
            }
            member.setId(nextId());
            member.setTeamId(team.getId());
            member.setActive(true);
            members.put(member.getId(), member);
            persist("registerTeamMember[db]", () -> database.getTeamMemberProvider().saveRecord(member));
            log.info("registerTeamMember[1]: member {} {} registered in team '{}' with id={}",
                    member.getFirstName(), member.getLastName(), team.getName(), member.getId());
            recordHistory("registerTeamMember", member);
            return member;
        } catch (RuntimeException ex) {
            recordHistory("registerTeamMember", member, HistoryStatus.FAULT);
            throw logAndRethrow("registerTeamMember[err]", ex);
        }
    }

    /**
     * Updates personal and professional data of a team member.
     *
     * @param memberId    identifier of the member to update
     * @param updatedData new member data
     * @return updated member
     */
    public TeamMember updateTeamMember(long memberId, TeamMember updatedData) {
        log.debug("updateTeamMember[0]: memberId={}", memberId);
        try {
            TeamMember existing = requireMember(memberId);
            if (updatedData == null) {
                throw new ValidationException("Updated team member must not be null");
            }
            if (!existing.getClass().equals(updatedData.getClass())) {
                throw new ValidationException("Team member type cannot be changed");
            }
            validateMember(updatedData);
            boolean emailExists = members.values().stream()
                    .filter(other -> !Objects.equals(other.getId(), memberId))
                    .anyMatch(other -> other.getEmail() != null
                            && other.getEmail().equalsIgnoreCase(updatedData.getEmail()));
            if (emailExists) {
                throw new ValidationException("Team member with email already exists: " + updatedData.getEmail());
            }
            updatedData.setId(existing.getId());
            updatedData.setTeamId(existing.getTeamId());
            updatedData.setActive(existing.isActive());
            members.put(memberId, updatedData);
            persist("updateTeamMember[db]", () -> database.getTeamMemberProvider().saveRecord(updatedData));
            log.info("updateTeamMember[1]: member id={} updated", memberId);
            recordHistory("updateTeamMember", updatedData);
            return updatedData;
        } catch (RuntimeException ex) {
            recordHistory("updateTeamMember", updatedData, HistoryStatus.FAULT);
            throw logAndRethrow("updateTeamMember[err]", ex);
        }
    }

    /**
     * Excludes (removes) a team member from the team.
     *
     * @param memberId member identifier
     * @return {@code true} when the member was removed
     */
    public boolean removeTeamMember(long memberId) {
        log.debug("removeTeamMember[0]: memberId={}", memberId);
        TeamMember target = members.get(memberId);
        try {
            TeamMember existing = requireMember(memberId);
            existing.setActive(false);
            members.remove(memberId);
            persist("removeTeamMember[db]", () -> database.getTeamMemberProvider().deleteRecord(memberId));
            log.info("removeTeamMember[1]: member {} {} (id={}) excluded from team id={}",
                    existing.getFirstName(), existing.getLastName(), memberId, existing.getTeamId());
            recordHistory("removeTeamMember", existing);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("removeTeamMember", target, HistoryStatus.FAULT);
            throw logAndRethrow("removeTeamMember[err]", ex);
        }
    }

    /**
     * Finds a team member by identifier.
     *
     * @param id member identifier
     * @return optional member
     */
    public Optional<TeamMember> getMemberById(long id) {
        Optional<TeamMember> result = Optional.ofNullable(members.get(id));
        log.debug("getMemberById[0]: id={}, found={}", id, result.isPresent());
        return result;
    }

    /**
     * Returns all team members.
     *
     * @return immutable list of members
     */
    public List<TeamMember> getAllMembers() {
        log.debug("getAllMembers[0]: returning {} members", members.size());
        return List.copyOf(members.values());
    }

    /**
     * Assigns an engineering specialization to an engineer.
     *
     * @param memberId           engineer identifier
     * @param specialization     engineering specialization
     * @param certificationLevel certification level
     * @param tireSpecialist     whether the engineer is a tire specialist
     * @return updated engineer
     */
    public Engineer assignEngineerSpecialization(long memberId, String specialization,
                                                 String certificationLevel, boolean tireSpecialist) {
        log.debug("assignEngineerSpecialization[0]: memberId={}, specialization={}", memberId, specialization);
        TeamMember target = members.get(memberId);
        try {
            TeamMember member = requireMember(memberId);
            if (!(member instanceof Engineer engineer)) {
                throw new ValidationException("Member id=" + memberId + " is not an engineer");
            }
            requireText(specialization, "specialization");
            requireText(certificationLevel, "certificationLevel");
            engineer.setSpecialization(specialization.trim());
            engineer.setCertificationLevel(certificationLevel.trim());
            engineer.setTireSpecialist(tireSpecialist);
            persist("assignEngineerSpecialization[db]",
                    () -> database.getTeamMemberProvider().saveRecord(engineer));
            log.info("assignEngineerSpecialization[1]: engineer id={} specialization='{}', tireSpecialist={}",
                    memberId, engineer.getSpecialization(), tireSpecialist);
            recordHistory("assignEngineerSpecialization", engineer);
            return engineer;
        } catch (RuntimeException ex) {
            recordHistory("assignEngineerSpecialization", target, HistoryStatus.FAULT);
            throw logAndRethrow("assignEngineerSpecialization[err]", ex);
        }
    }

    // ---------------------------------------------------------------------
    // Cars and setups
    // ---------------------------------------------------------------------

    /**
     * Adds a car to the team fleet.
     *
     * @param teamId owning team identifier
     * @param car    car to add
     * @return saved car with generated identifier
     */
    public Car addCar(long teamId, Car car) {
        log.debug("addCar[0]: teamId={}, car={}", teamId, car);
        try {
            Team team = requireTeam(teamId);
            validateCar(car);
            boolean chassisExists = cars.values().stream()
                    .anyMatch(existing -> existing.getChassisNumber().equalsIgnoreCase(car.getChassisNumber()));
            if (chassisExists) {
                throw new ValidationException("Car with chassis number already exists: " + car.getChassisNumber());
            }
            car.setId(nextId());
            car.setTeamId(team.getId());
            if (car.getRole() == null) {
                car.setRole(CarRole.RACE_CAR);
            }
            car.setStatus(CarStatus.READY);
            if (car.getMileageKm() < 0) {
                car.setMileageKm(0.0);
            }
            cars.put(car.getId(), car);
            persist("addCar[db]", () -> database.getCarProvider().saveRecord(car));
            log.info("addCar[1]: car '{}' ({}) added to team '{}' with id={}",
                    car.getModel(), car.getChassisNumber(), team.getName(), car.getId());
            recordHistory("addCar", car);
            return car;
        } catch (RuntimeException ex) {
            recordHistory("addCar", car, HistoryStatus.FAULT);
            throw logAndRethrow("addCar[err]", ex);
        }
    }

    /**
     * Finds a car by identifier.
     *
     * @param id car identifier
     * @return optional car
     */
    public Optional<Car> getCarById(long id) {
        Optional<Car> result = Optional.ofNullable(cars.get(id));
        log.debug("getCarById[0]: id={}, found={}", id, result.isPresent());
        return result;
    }

    /**
     * Returns all cars.
     *
     * @return immutable list of cars
     */
    public List<Car> getAllCars() {
        log.debug("getAllCars[0]: returning {} cars", cars.size());
        return List.copyOf(cars.values());
    }

    /**
     * Changes car configuration and saves a new immutable setup version.
     *
     * @param carId      car identifier
     * @param engineerId engineer identifier
     * @param setup      new setup parameters
     * @return saved setup version
     */
    public CarSetup changeCarConfiguration(long carId, long engineerId, CarSetup setup) {
        log.debug("changeCarConfiguration[0]: carId={}, engineerId={}", carId, engineerId);
        try {
            Car car = requireCar(carId);
            if (car.getStatus() == CarStatus.DECOMMISSIONED) {
                throw new ValidationException("Cannot configure decommissioned car id=" + carId);
            }
            TeamMember member = requireMember(engineerId);
            if (!(member instanceof Engineer engineer)) {
                throw new ValidationException("Member id=" + engineerId + " is not an engineer");
            }
            if (!engineer.isActive()) {
                throw new ValidationException("Engineer id=" + engineerId + " is not active");
            }
            if (car.getTeamId() == null || !Objects.equals(car.getTeamId(), engineer.getTeamId())) {
                throw new ValidationException("Engineer and car must belong to the same team");
            }
            validateCarSetup(setup);
            long versionCount = carSetups.values().stream()
                    .filter(existing -> Objects.equals(existing.getCarId(), carId))
                    .count();
            setup.setId(nextId());
            setup.setCarId(carId);
            setup.setEngineerId(engineerId);
            if (setup.getCreatedAt() == null) {
                setup.setCreatedAt(LocalDateTime.now());
            }
            if (setup.getVersionTag() == null || setup.getVersionTag().isBlank()) {
                setup.setVersionTag("v" + (versionCount + 1));
            }
            carSetups.put(setup.getId(), setup);
            persist("changeCarConfiguration[db]", () -> database.getCarSetupProvider().saveRecord(setup));
            log.info("changeCarConfiguration[1]: car id={} saved setup version '{}' (id={}) by engineer id={}",
                    carId, setup.getVersionTag(), setup.getId(), engineerId);
            recordHistory("changeCarConfiguration", setup);
            return setup;
        } catch (RuntimeException ex) {
            recordHistory("changeCarConfiguration", setup, HistoryStatus.FAULT);
            throw logAndRethrow("changeCarConfiguration[err]", ex);
        }
    }

    /**
     * Returns saved setup versions of a car ordered by creation time.
     *
     * @param carId car identifier
     * @return immutable list of setup versions
     */
    public List<CarSetup> getCarSetups(long carId) {
        log.debug("getCarSetups[0]: carId={}", carId);
        try {
            requireCar(carId);
            List<CarSetup> result = carSetups.values().stream()
                    .filter(setup -> Objects.equals(setup.getCarId(), carId))
                    .sorted(Comparator.comparing(CarSetup::getCreatedAt,
                                    Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(CarSetup::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                    .collect(Collectors.toList());
            log.debug("getCarSetups[1]: found {} setup versions for car id={}", result.size(), carId);
            return Collections.unmodifiableList(result);
        } catch (RuntimeException ex) {
            throw logAndRethrow("getCarSetups[err]", ex);
        }
    }

    /**
     * Decommissions a car so that it can no longer participate in races.
     *
     * @param carId car identifier
     * @return updated car
     */
    public Car decommissionCar(long carId) {
        log.debug("decommissionCar[0]: carId={}", carId);
        try {
            Car car = requireCar(carId);
            if (car.getStatus() == CarStatus.DECOMMISSIONED) {
                throw new ValidationException("Car id=" + carId + " is already decommissioned");
            }
            car.setStatus(CarStatus.DECOMMISSIONED);
            persist("decommissionCar[db]", () -> database.getCarProvider().saveRecord(car));
            log.info("decommissionCar[1]: car id={} decommissioned", carId);
            recordHistory("decommissionCar", car);
            return car;
        } catch (RuntimeException ex) {
            recordHistory("decommissionCar", cars.get(carId), HistoryStatus.FAULT);
            throw logAndRethrow("decommissionCar[err]", ex);
        }
    }

    /**
     * Updates technical attributes of an existing car while preserving its owner and status.
     *
     * @param carId       car identifier
     * @param updatedData new car data
     * @return updated car
     */
    public Car updateCar(long carId, Car updatedData) {
        log.debug("updateCar[0]: carId={}", carId);
        try {
            Car existing = requireCar(carId);
            if (updatedData == null) {
                throw new ValidationException("Updated car must not be null");
            }
            validateCar(updatedData);
            boolean chassisExists = cars.values().stream()
                    .filter(car -> !Objects.equals(car.getId(), carId))
                    .anyMatch(car -> car.getChassisNumber() != null
                            && car.getChassisNumber().equalsIgnoreCase(updatedData.getChassisNumber()));
            if (chassisExists) {
                throw new ValidationException("Car with chassis number already exists: "
                        + updatedData.getChassisNumber());
            }
            updatedData.setId(existing.getId());
            updatedData.setTeamId(existing.getTeamId());
            if (updatedData.getRole() == null) {
                updatedData.setRole(existing.getRole());
            }
            if (updatedData.getStatus() == null) {
                updatedData.setStatus(existing.getStatus());
            }
            cars.put(carId, updatedData);
            persist("updateCar[db]", () -> database.getCarProvider().saveRecord(updatedData));
            log.info("updateCar[1]: car id={} updated", carId);
            recordHistory("updateCar", updatedData);
            return updatedData;
        } catch (RuntimeException ex) {
            recordHistory("updateCar", updatedData, HistoryStatus.FAULT);
            throw logAndRethrow("updateCar[err]", ex);
        }
    }

    /**
     * Deletes a car together with its setups, maintenance records and race entries.
     * Tire sets previously mounted on the car are detached.
     *
     * @param carId car identifier
     * @return {@code true} when the car was deleted
     */
    public boolean deleteCar(long carId) {
        log.debug("deleteCar[0]: carId={}", carId);
        Car target = cars.get(carId);
        try {
            Car existing = requireCar(carId);
            List<RaceEntry> carEntries = raceEntries.values().stream()
                    .filter(entry -> Objects.equals(entry.getCarId(), carId))
                    .collect(Collectors.toList());
            for (RaceEntry entry : carEntries) {
                reverseRaceEntryStats(entry);
                raceEntries.remove(entry.getId());
                tireUsageRecords.values().forEach(usage -> {
                    if (Objects.equals(usage.getRaceEntryId(), entry.getId())) {
                        usage.setRaceEntryId(null);
                    }
                });
            }
            carSetups.entrySet().removeIf(entry -> Objects.equals(entry.getValue().getCarId(), carId));
            maintenanceRecords.entrySet().removeIf(
                    entry -> Objects.equals(entry.getValue().getCarId(), carId));
            tireSets.values().forEach(tireSet -> {
                if (Objects.equals(tireSet.getCarId(), carId)) {
                    tireSet.setCarId(null);
                }
            });
            cars.remove(carId);
            repairCostsByCar.remove(carId);
            persist("deleteCar[db]", () -> database.getCarProvider().deleteRecord(carId));
            log.info("deleteCar[1]: car id={} deleted", carId);
            recordHistory("deleteCar", existing);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("deleteCar", target, HistoryStatus.FAULT);
            throw logAndRethrow("deleteCar[err]", ex);
        }
    }

    /**
     * Finds a car setup by identifier.
     *
     * @param id setup identifier
     * @return optional setup
     */
    public Optional<CarSetup> getCarSetupById(long id) {
        Optional<CarSetup> result = Optional.ofNullable(carSetups.get(id));
        log.debug("getCarSetupById[0]: id={}, found={}", id, result.isPresent());
        return result;
    }

    /**
     * Returns all saved car setup versions.
     *
     * @return immutable setup list
     */
    public List<CarSetup> getAllCarSetups() {
        log.debug("getAllCarSetups[0]: returning {} setups", carSetups.size());
        return List.copyOf(carSetups.values());
    }

    /**
     * Updates an existing car setup version.
     *
     * @param setupId     setup identifier
     * @param updatedData new setup data
     * @return updated setup
     */
    public CarSetup updateCarSetup(long setupId, CarSetup updatedData) {
        log.debug("updateCarSetup[0]: setupId={}", setupId);
        try {
            CarSetup existing = requireCarSetup(setupId);
            if (updatedData == null) {
                throw new ValidationException("Updated car setup must not be null");
            }
            Car car = requireCar(existing.getCarId());
            if (car.getStatus() == CarStatus.DECOMMISSIONED) {
                throw new ValidationException("Cannot configure decommissioned car id=" + car.getId());
            }
            Long engineerId = updatedData.getEngineerId() == null
                    ? existing.getEngineerId() : updatedData.getEngineerId();
            if (engineerId != null) {
                TeamMember member = requireMember(engineerId);
                if (!(member instanceof Engineer engineer)) {
                    throw new ValidationException("Member id=" + engineerId + " is not an engineer");
                }
                if (!engineer.isActive()) {
                    throw new ValidationException("Engineer id=" + engineerId + " is not active");
                }
                if (car.getTeamId() == null || !Objects.equals(car.getTeamId(), engineer.getTeamId())) {
                    throw new ValidationException("Engineer and car must belong to the same team");
                }
            }
            validateCarSetup(updatedData);
            updatedData.setId(existing.getId());
            updatedData.setCarId(existing.getCarId());
            updatedData.setEngineerId(engineerId);
            if (updatedData.getCreatedAt() == null) {
                updatedData.setCreatedAt(existing.getCreatedAt());
            }
            if (updatedData.getVersionTag() == null || updatedData.getVersionTag().isBlank()) {
                updatedData.setVersionTag(existing.getVersionTag());
            }
            carSetups.put(setupId, updatedData);
            persist("updateCarSetup[db]", () -> database.getCarSetupProvider().saveRecord(updatedData));
            log.info("updateCarSetup[1]: setup id={} updated", setupId);
            recordHistory("updateCarSetup", updatedData);
            return updatedData;
        } catch (RuntimeException ex) {
            recordHistory("updateCarSetup", updatedData, HistoryStatus.FAULT);
            throw logAndRethrow("updateCarSetup[err]", ex);
        }
    }

    /**
     * Deletes a car setup version.
     *
     * @param setupId setup identifier
     * @return {@code true} when the setup was deleted
     */
    public boolean deleteCarSetup(long setupId) {
        log.debug("deleteCarSetup[0]: setupId={}", setupId);
        CarSetup target = carSetups.get(setupId);
        try {
            CarSetup existing = requireCarSetup(setupId);
            carSetups.remove(setupId);
            persist("deleteCarSetup[db]", () -> database.getCarSetupProvider().deleteRecord(setupId));
            log.info("deleteCarSetup[1]: setup id={} deleted", setupId);
            recordHistory("deleteCarSetup", existing);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("deleteCarSetup", target, HistoryStatus.FAULT);
            throw logAndRethrow("deleteCarSetup[err]", ex);
        }
    }

    // ---------------------------------------------------------------------
    // Races and entries
    // ---------------------------------------------------------------------

    /**
     * Creates a new championship round.
     *
     * @param race race description
     * @return saved race with generated identifier
     */
    public Race createRace(Race race) {
        log.debug("createRace[0]: creating race={}", race);
        try {
            validateRace(race);
            boolean roundExists = races.values().stream()
                    .anyMatch(existing -> existing.getChampionshipName().equalsIgnoreCase(race.getChampionshipName())
                            && existing.getRoundNumber() == race.getRoundNumber());
            if (roundExists) {
                throw new ValidationException("Championship round already exists: "
                        + race.getChampionshipName() + " round " + race.getRoundNumber());
            }
            race.setId(nextId());
            races.put(race.getId(), race);
            persist("createRace[db]", () -> database.getRaceProvider().saveRecord(race));
            log.info("createRace[1]: race '{}' (round {}) created with id={}",
                    race.getName(), race.getRoundNumber(), race.getId());
            recordHistory("createRace", race);
            return race;
        } catch (RuntimeException ex) {
            recordHistory("createRace", race, HistoryStatus.FAULT);
            throw logAndRethrow("createRace[err]", ex);
        }
    }

    /**
     * Finds a race by identifier.
     *
     * @param id race identifier
     * @return optional race
     */
    public Optional<Race> getRaceById(long id) {
        Optional<Race> result = Optional.ofNullable(races.get(id));
        log.debug("getRaceById[0]: id={}, found={}", id, result.isPresent());
        return result;
    }

    /**
     * Returns all races.
     *
     * @return immutable list of races
     */
    public List<Race> getAllRaces() {
        log.debug("getAllRaces[0]: returning {} races", races.size());
        return List.copyOf(races.values());
    }

    /**
     * Updates an existing championship round.
     *
     * @param raceId      race identifier
     * @param updatedData new race data
     * @return updated race
     */
    public Race updateRace(long raceId, Race updatedData) {
        log.debug("updateRace[0]: raceId={}", raceId);
        try {
            Race existing = requireRace(raceId);
            if (updatedData == null) {
                throw new ValidationException("Updated race must not be null");
            }
            validateRace(updatedData);
            boolean roundExists = races.values().stream()
                    .filter(race -> !Objects.equals(race.getId(), raceId))
                    .anyMatch(race -> race.getChampionshipName().equalsIgnoreCase(updatedData.getChampionshipName())
                            && race.getRoundNumber() == updatedData.getRoundNumber());
            if (roundExists) {
                throw new ValidationException("Championship round already exists: "
                        + updatedData.getChampionshipName() + " round " + updatedData.getRoundNumber());
            }
            updatedData.setId(existing.getId());
            races.put(raceId, updatedData);
            persist("updateRace[db]", () -> database.getRaceProvider().saveRecord(updatedData));
            log.info("updateRace[1]: race id={} updated", raceId);
            recordHistory("updateRace", updatedData);
            return updatedData;
        } catch (RuntimeException ex) {
            recordHistory("updateRace", updatedData, HistoryStatus.FAULT);
            throw logAndRethrow("updateRace[err]", ex);
        }
    }

    /**
     * Deletes a race together with its entries; transports and tire usages referencing
     * deleted entries are detached.
     *
     * @param raceId race identifier
     * @return {@code true} when the race was deleted
     */
    public boolean deleteRace(long raceId) {
        log.debug("deleteRace[0]: raceId={}", raceId);
        Race target = races.get(raceId);
        try {
            Race existing = requireRace(raceId);
            List<RaceEntry> raceEntriesToDelete = raceEntries.values().stream()
                    .filter(entry -> Objects.equals(entry.getRaceId(), raceId))
                    .collect(Collectors.toList());
            for (RaceEntry entry : raceEntriesToDelete) {
                reverseRaceEntryStats(entry);
                raceEntries.remove(entry.getId());
                tireUsageRecords.values().forEach(usage -> {
                    if (Objects.equals(usage.getRaceEntryId(), entry.getId())) {
                        usage.setRaceEntryId(null);
                    }
                });
            }
            logisticsTransports.values().forEach(transport -> {
                if (Objects.equals(transport.getRaceId(), raceId)) {
                    transport.setRaceId(null);
                }
            });
            races.remove(raceId);
            persist("deleteRace[db]", () -> database.getRaceProvider().deleteRecord(raceId));
            log.info("deleteRace[1]: race id={} deleted", raceId);
            recordHistory("deleteRace", existing);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("deleteRace", target, HistoryStatus.FAULT);
            throw logAndRethrow("deleteRace[err]", ex);
        }
    }

    /**
     * Checks whether a car is ready to enter a race.
     *
     * @param car car to check
     * @return {@code true} when the car is ready
     */
    public boolean checkCarReadiness(Car car) {
        log.debug("checkCarReadiness[0]: car={}", car == null ? null : car.getId());
        try {
            boolean ready = car != null && car.getStatus() == CarStatus.READY && car.getTeamId() != null;
            log.debug("checkCarReadiness[1]: car={} ready={}", car == null ? null : car.getId(), ready);
            return ready;
        } catch (RuntimeException ex) {
            throw logAndRethrow("checkCarReadiness[err]", ex);
        }
    }

    /**
     * Checks whether a driver is cleared to participate in a race on the specified date.
     *
     * @param driver   driver to check
     * @param raceDate race date
     * @return {@code true} when the driver has an active medical clearance and valid license
     */
    public boolean checkDriverClearance(Driver driver, LocalDate raceDate) {
        log.debug("checkDriverClearance[0]: driver={}, raceDate={}", driver == null ? null : driver.getId(), raceDate);
        try {
            if (driver == null || raceDate == null) {
                return false;
            }
            boolean cleared = driver.isActive()
                    && driver.isMedicalCleared()
                    && driver.getLicenseExpiryDate() != null
                    && !driver.getLicenseExpiryDate().isBefore(raceDate)
                    && driver.getLicenseNumber() != null
                    && !driver.getLicenseNumber().isBlank()
                    && driver.getRacingNumber() > 0;
            log.debug("checkDriverClearance[1]: driver={} cleared={}", driver.getId(), cleared);
            return cleared;
        } catch (RuntimeException ex) {
            throw logAndRethrow("checkDriverClearance[err]", ex);
        }
    }

    /**
     * Enters a crew (driver and car) into a race after readiness and clearance checks.
     *
     * @param raceId   race identifier
     * @param driverId driver identifier
     * @param carId    car identifier
     * @return created race entry
     */
    public RaceEntry enterRace(long raceId, long driverId, long carId) {
        log.debug("enterRace[0]: raceId={}, driverId={}, carId={}", raceId, driverId, carId);
        RaceEntry entry = new RaceEntry();
        entry.setRaceId(raceId);
        entry.setDriverId(driverId);
        entry.setCarId(carId);
        try {
            Race race = requireRace(raceId);
            TeamMember member = requireMember(driverId);
            if (!(member instanceof Driver driver)) {
                throw new ValidationException("Member id=" + driverId + " is not a driver");
            }
            Car car = requireCar(carId);
            if (!checkDriverClearance(driver, race.getRaceDate())) {
                throw new ValidationException("Driver id=" + driverId + " is not cleared for race id=" + raceId);
            }
            if (!checkCarReadiness(car)) {
                throw new ValidationException("Car id=" + carId + " is not ready for race id=" + raceId);
            }
            if (driver.getTeamId() == null || !Objects.equals(driver.getTeamId(), car.getTeamId())) {
                throw new ValidationException("Driver and car must belong to the same team");
            }
            boolean driverAlreadyEntered = raceEntries.values().stream()
                    .anyMatch(item -> Objects.equals(item.getRaceId(), raceId)
                            && Objects.equals(item.getDriverId(), driverId));
            if (driverAlreadyEntered) {
                throw new ValidationException("Driver id=" + driverId + " is already entered in race id=" + raceId);
            }
            boolean carAlreadyEntered = raceEntries.values().stream()
                    .anyMatch(item -> Objects.equals(item.getRaceId(), raceId)
                            && Objects.equals(item.getCarId(), carId));
            if (carAlreadyEntered) {
                throw new ValidationException("Car id=" + carId + " is already entered in race id=" + raceId);
            }
            long entriesInRace = raceEntries.values().stream()
                    .filter(item -> Objects.equals(item.getRaceId(), raceId))
                    .count();
            entry.setId(nextId());
            entry.setRegistrationDate(LocalDateTime.now());
            entry.setGridPosition((int) entriesInRace + 1);
            entry.setFinishPosition(0);
            entry.setPitStopsCount(0);
            entry.setPointsEarned(0);
            entry.setFinished(false);
            raceEntries.put(entry.getId(), entry);
            persist("enterRace[db]", () -> database.getRaceEntryProvider().saveRecord(entry));
            log.info("enterRace[1]: driver id={} with car id={} entered race id={} (entry id={})",
                    driverId, carId, raceId, entry.getId());
            recordHistory("enterRace", entry);
            return entry;
        } catch (RuntimeException ex) {
            recordHistory("enterRace", entry, HistoryStatus.FAULT);
            throw logAndRethrow("enterRace[err]", ex);
        }
    }

    /**
     * Returns entries of a race.
     *
     * @param raceId race identifier
     * @return immutable list of race entries
     */
    public List<RaceEntry> getRaceEntries(long raceId) {
        log.debug("getRaceEntries[0]: raceId={}", raceId);
        try {
            requireRace(raceId);
            List<RaceEntry> result = raceEntries.values().stream()
                    .filter(entry -> Objects.equals(entry.getRaceId(), raceId))
                    .sorted(Comparator.comparing(RaceEntry::getGridPosition)
                            .thenComparing(RaceEntry::getId))
                    .collect(Collectors.toList());
            log.debug("getRaceEntries[1]: found {} entries for race id={}", result.size(), raceId);
            return Collections.unmodifiableList(result);
        } catch (RuntimeException ex) {
            throw logAndRethrow("getRaceEntries[err]", ex);
        }
    }

    /**
     * Finds a race entry by identifier.
     *
     * @param entryId entry identifier
     * @return optional race entry
     */
    public Optional<RaceEntry> getRaceEntryById(long entryId) {
        Optional<RaceEntry> result = Optional.ofNullable(raceEntries.get(entryId));
        log.debug("getRaceEntryById[0]: id={}, found={}", entryId, result.isPresent());
        return result;
    }

    /**
     * Returns all race entries ordered by race and grid position.
     *
     * @return immutable list of race entries
     */
    public List<RaceEntry> getAllRaceEntries() {
        log.debug("getAllRaceEntries[0]: returning {} entries", raceEntries.size());
        return raceEntries.values().stream()
                .sorted(Comparator.comparing(RaceEntry::getRaceId)
                        .thenComparing(RaceEntry::getGridPosition)
                        .thenComparing(RaceEntry::getId))
                .collect(Collectors.toUnmodifiableList());
    }

    /**
     * Updates technical entry details (grid position, best lap time and pit stops count).
     *
     * @param entryId       race entry identifier
     * @param gridPosition  new grid position (1-based)
     * @param bestLapTime   best lap time
     * @param pitStopsCount number of pit stops
     * @return updated race entry
     */
    public RaceEntry updateRaceEntry(long entryId, int gridPosition, String bestLapTime, int pitStopsCount) {
        log.debug("updateRaceEntry[0]: entryId={}", entryId);
        RaceEntry entry = raceEntries.get(entryId);
        try {
            if (entry == null) {
                throw new EntityNotFoundException("Race entry not found: id=" + entryId);
            }
            if (gridPosition <= 0) {
                throw new ValidationException("Grid position must be positive");
            }
            if (pitStopsCount < 0) {
                throw new ValidationException("Pit stops count must not be negative");
            }
            entry.setGridPosition(gridPosition);
            entry.setBestLapTime(bestLapTime == null || bestLapTime.isBlank() ? null : bestLapTime.trim());
            entry.setPitStopsCount(pitStopsCount);
            persist("updateRaceEntry[db]", () -> database.getRaceEntryProvider().saveRecord(entry));
            log.info("updateRaceEntry[1]: entry id={} updated", entryId);
            recordHistory("updateRaceEntry", entry);
            return entry;
        } catch (RuntimeException ex) {
            recordHistory("updateRaceEntry", entry, HistoryStatus.FAULT);
            throw logAndRethrow("updateRaceEntry[err]", ex);
        }
    }

    /**
     * Deletes a race entry; driver statistics are recalculated and tire usages are detached.
     *
     * @param entryId race entry identifier
     * @return {@code true} when the entry was deleted
     */
    public boolean deleteRaceEntry(long entryId) {
        log.debug("deleteRaceEntry[0]: entryId={}", entryId);
        RaceEntry target = raceEntries.get(entryId);
        try {
            RaceEntry existing = raceEntries.get(entryId);
            if (existing == null) {
                throw new EntityNotFoundException("Race entry not found: id=" + entryId);
            }
            reverseRaceEntryStats(existing);
            tireUsageRecords.values().forEach(usage -> {
                if (Objects.equals(usage.getRaceEntryId(), entryId)) {
                    usage.setRaceEntryId(null);
                }
            });
            raceEntries.remove(entryId);
            persist("deleteRaceEntry[db]", () -> database.getRaceEntryProvider().deleteRecord(entryId));
            log.info("deleteRaceEntry[1]: entry id={} deleted", entryId);
            recordHistory("deleteRaceEntry", existing);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("deleteRaceEntry", target, HistoryStatus.FAULT);
            throw logAndRethrow("deleteRaceEntry[err]", ex);
        }
    }

    /**
     * Calculates driver points for a finished position according to the championship points table.
     *
     * @param finishPosition final position (1-based)
     * @return earned points, or 0 for positions outside the points zone
     * @throws ValidationException if finish position is not positive
     */
    public int calculatePoints(int finishPosition) {
        log.debug("calculatePoints[0]: finishPosition={}", finishPosition);
        try {
            if (finishPosition <= 0) {
                throw new ValidationException("Finish position must be positive: " + finishPosition);
            }
            int points = finishPosition <= POINTS_BY_POSITION.length
                    ? POINTS_BY_POSITION[finishPosition - 1]
                    : 0;
            log.debug("calculatePoints[1]: position={} gives {} points", finishPosition, points);
            return points;
        } catch (RuntimeException ex) {
            throw logAndRethrow("calculatePoints[err]", ex);
        }
    }

    /**
     * Records a race result for an entry, calculates points and updates driver statistics.
     *
     * @param raceId          race identifier
     * @param entryId         race entry identifier
     * @param finishPosition  final position (0 for DNF)
     * @param bestLapTime     best lap time string
     * @param pitStopsCount   number of pit stops
     * @param finished        whether the driver finished the race
     * @param dnfReason       retirement reason, required when {@code finished} is false
     * @return updated race entry
     */
    public RaceEntry recordRaceResult(long raceId, long entryId, int finishPosition, String bestLapTime,
                                      int pitStopsCount, boolean finished, String dnfReason) {
        log.debug("recordRaceResult[0]: raceId={}, entryId={}, position={}, finished={}",
                raceId, entryId, finishPosition, finished);
        RaceEntry entry = raceEntries.get(entryId);
        try {
            requireRace(raceId);
            if (entry == null) {
                throw new EntityNotFoundException("Race entry not found: id=" + entryId);
            }
            if (!Objects.equals(entry.getRaceId(), raceId)) {
                throw new ValidationException("Race entry id=" + entryId + " does not belong to race id=" + raceId);
            }
            if (entry.isFinished() || entry.getFinishPosition() != 0 || entry.getDnfReason() != null) {
                throw new ValidationException("Race result for entry id=" + entryId + " is already recorded");
            }
            if (pitStopsCount < 0) {
                throw new ValidationException("Pit stops count must not be negative");
            }
            if (finished) {
                if (finishPosition <= 0) {
                    throw new ValidationException("Finished driver must have a positive finish position");
                }
                if (dnfReason != null && !dnfReason.isBlank()) {
                    throw new ValidationException("Finished driver must not have a DNF reason");
                }
                boolean positionTaken = raceEntries.values().stream()
                        .anyMatch(other -> !Objects.equals(other.getId(), entryId)
                                && Objects.equals(other.getRaceId(), raceId)
                                && other.isFinished()
                                && other.getFinishPosition() == finishPosition);
                if (positionTaken) {
                    throw new ValidationException("Finish position " + finishPosition
                            + " is already taken in race id=" + raceId);
                }
                int points = calculatePoints(finishPosition);
                entry.setFinishPosition(finishPosition);
                entry.setPointsEarned(points);
                entry.setFinished(true);
                entry.setDnfReason(null);
                TeamMember member = members.get(entry.getDriverId());
                if (member instanceof Driver driver) {
                    driver.setTotalPoints(driver.getTotalPoints() + points);
                    if (finishPosition == 1) {
                        driver.setWinsCount(driver.getWinsCount() + 1);
                    }
                }
                log.info("recordRaceResult[1]: entry id={} finished at position {} with {} points",
                        entryId, finishPosition, points);
            } else {
                if (dnfReason == null || dnfReason.isBlank()) {
                    throw new ValidationException("DNF reason is required for a retired driver");
                }
                entry.setFinishPosition(0);
                entry.setPointsEarned(0);
                entry.setFinished(false);
                entry.setDnfReason(dnfReason.trim());
                log.info("recordRaceResult[2]: entry id={} retired: {}", entryId, entry.getDnfReason());
            }
            entry.setBestLapTime(bestLapTime);
            entry.setPitStopsCount(pitStopsCount);
            TeamMember resultDriver = members.get(entry.getDriverId());
            if (resultDriver instanceof Driver) {
                persist("recordRaceResult[db-driver]", () -> database.getTeamMemberProvider().saveRecord(resultDriver));
            }
            persist("recordRaceResult[db]", () -> database.getRaceEntryProvider().saveRecord(entry));
            recordHistory("recordRaceResult", entry);
            return entry;
        } catch (RuntimeException ex) {
            recordHistory("recordRaceResult", entry, HistoryStatus.FAULT);
            throw logAndRethrow("recordRaceResult[err]", ex);
        }
    }

    // ---------------------------------------------------------------------
    // Maintenance
    // ---------------------------------------------------------------------

    /**
     * Plans a technical maintenance procedure for a car.
     *
     * @param carId           car identifier
     * @param maintenanceType maintenance type
     * @param scheduledDate   scheduled date
     * @param workDescription planned work description
     * @return created maintenance record
     */
    public MaintenanceRecord planMaintenance(long carId, String maintenanceType,
                                             LocalDate scheduledDate, String workDescription) {
        log.debug("planMaintenance[0]: carId={}, type={}", carId, maintenanceType);
        MaintenanceRecord record = new MaintenanceRecord();
        record.setCarId(carId);
        record.setMaintenanceType(maintenanceType == null ? null : maintenanceType.trim());
        record.setScheduledDate(scheduledDate);
        record.setWorkDescription(workDescription);
        record.setWheelAlignmentChecked(false);
        record.setLaborHours(0.0);
        record.setStatus(MaintenanceStatus.PLANNED);
        try {
            Car car = requireCar(carId);
            if (car.getStatus() == CarStatus.DECOMMISSIONED) {
                throw new ValidationException("Cannot plan maintenance for decommissioned car id=" + carId);
            }
            requireText(maintenanceType, "maintenanceType");
            if (scheduledDate == null) {
                throw new ValidationException("Scheduled maintenance date must not be null");
            }
            record.setId(nextId());
            maintenanceRecords.put(record.getId(), record);
            persist("planMaintenance[db]", () -> database.getMaintenanceRecordProvider().saveRecord(record));
            log.info("planMaintenance[1]: maintenance id={} planned for car id={} on {}",
                    record.getId(), carId, scheduledDate);
            recordHistory("planMaintenance", record);
            return record;
        } catch (RuntimeException ex) {
            recordHistory("planMaintenance", record, HistoryStatus.FAULT);
            throw logAndRethrow("planMaintenance[err]", ex);
        }
    }

    /**
     * Performs planned maintenance: updates the record and car state and registers repair costs.
     *
     * @param recordId             maintenance record identifier
     * @param mechanicId           mechanic identifier
     * @param completedDate        actual completion date
     * @param workDescription      performed work description
     * @param wheelAlignmentChecked whether wheel alignment was checked
     * @param laborHours           spent labor hours
     * @param repairCost           repair cost (0 if no expense)
     * @return completed maintenance record
     */
    public MaintenanceRecord performMaintenance(long recordId, long mechanicId, LocalDate completedDate,
                                                String workDescription, boolean wheelAlignmentChecked,
                                                double laborHours, double repairCost) {
        log.debug("performMaintenance[0]: recordId={}, mechanicId={}, repairCost={}",
                recordId, mechanicId, repairCost);
        MaintenanceRecord record = maintenanceRecords.get(recordId);
        try {
            if (record == null) {
                throw new EntityNotFoundException("Maintenance record not found: id=" + recordId);
            }
            if (record.getStatus() == MaintenanceStatus.COMPLETED
                    || record.getStatus() == MaintenanceStatus.CANCELLED) {
                throw new ValidationException("Maintenance record id=" + recordId
                        + " cannot be performed in status " + record.getStatus());
            }
            TeamMember member = requireMember(mechanicId);
            if (!(member instanceof Mechanic mechanic)) {
                throw new ValidationException("Member id=" + mechanicId + " is not a mechanic");
            }
            if (!mechanic.isActive()) {
                throw new ValidationException("Mechanic id=" + mechanicId + " is not active");
            }
            Car car = requireCar(record.getCarId());
            if (car.getTeamId() == null || !Objects.equals(car.getTeamId(), mechanic.getTeamId())) {
                throw new ValidationException("Mechanic and car must belong to the same team");
            }
            if (completedDate == null) {
                throw new ValidationException("Completion date must not be null");
            }
            if (completedDate.isBefore(record.getScheduledDate())) {
                throw new ValidationException("Completion date cannot be earlier than scheduled date");
            }
            requireText(workDescription, "workDescription");
            if (laborHours <= 0) {
                throw new ValidationException("Labor hours must be positive");
            }
            if (repairCost < 0) {
                throw new ValidationException("Repair cost must not be negative");
            }
            Team team = requireTeam(car.getTeamId());

            record.setMechanicId(mechanicId);
            record.setCompletedDate(completedDate);
            record.setWorkDescription(workDescription.trim());
            record.setWheelAlignmentChecked(wheelAlignmentChecked);
            record.setLaborHours(laborHours);
            record.setStatus(MaintenanceStatus.COMPLETED);
            if (car.getStatus() != CarStatus.DECOMMISSIONED) {
                car.setStatus(CarStatus.READY);
            }

            if (repairCost > 0) {
                FinancialTransaction transaction = new FinancialTransaction();
                transaction.setTransactionDate(completedDate);
                transaction.setType(TransactionType.EXPENSE);
                transaction.setCategory(FinanceCategory.MAINTENANCE);
                transaction.setAmount(repairCost);
                transaction.setCurrency(team.getBaseCurrency());
                transaction.setInvoiceNumber("MNT-" + recordId);
                transaction.setDescription("Maintenance #" + recordId + " for car "
                        + car.getChassisNumber() + ": " + workDescription.trim());
                addFinancialTransaction(team.getId(), transaction);
                repairCostsByCar.merge(car.getId(), repairCost, Double::sum);
            }
            persist("performMaintenance[db-record]",
                    () -> database.getMaintenanceRecordProvider().saveRecord(record));
            persist("performMaintenance[db-car]", () -> database.getCarProvider().saveRecord(car));
            log.info("performMaintenance[1]: maintenance id={} completed by mechanic id={}, car id={} is READY",
                    recordId, mechanicId, car.getId());
            recordHistory("performMaintenance", record);
            return record;
        } catch (RuntimeException ex) {
            recordHistory("performMaintenance", record, HistoryStatus.FAULT);
            throw logAndRethrow("performMaintenance[err]", ex);
        }
    }

    /**
     * Returns maintenance history sorted by scheduled date, optionally filtered by car.
     *
     * @param carId car identifier, or {@code null} to return history for all cars
     * @return immutable maintenance history list
     */
    public List<MaintenanceRecord> viewMaintenanceHistory(Long carId) {
        log.debug("viewMaintenanceHistory[0]: carId={}", carId);
        try {
            List<MaintenanceRecord> result = maintenanceRecords.values().stream()
                    .filter(record -> carId == null || Objects.equals(record.getCarId(), carId))
                    .sorted(Comparator.comparing(MaintenanceRecord::getScheduledDate)
                            .thenComparing(MaintenanceRecord::getId))
                    .collect(Collectors.toList());
            log.debug("viewMaintenanceHistory[1]: found {} records", result.size());
            return Collections.unmodifiableList(result);
        } catch (RuntimeException ex) {
            throw logAndRethrow("viewMaintenanceHistory[err]", ex);
        }
    }

    /**
     * Finds a maintenance record by identifier.
     *
     * @param id maintenance record identifier
     * @return optional maintenance record
     */
    public Optional<MaintenanceRecord> getMaintenanceRecordById(long id) {
        Optional<MaintenanceRecord> result = Optional.ofNullable(maintenanceRecords.get(id));
        log.debug("getMaintenanceRecordById[0]: id={}, found={}", id, result.isPresent());
        return result;
    }

    /**
     * Updates a planned maintenance record before it is performed.
     *
     * @param recordId        maintenance record identifier
     * @param maintenanceType new maintenance type
     * @param scheduledDate   new scheduled date
     * @param workDescription new work description
     * @return updated maintenance record
     */
    public MaintenanceRecord updateMaintenanceRecord(long recordId, String maintenanceType,
                                                     LocalDate scheduledDate, String workDescription) {
        log.debug("updateMaintenanceRecord[0]: recordId={}", recordId);
        MaintenanceRecord record = maintenanceRecords.get(recordId);
        try {
            if (record == null) {
                throw new EntityNotFoundException("Maintenance record not found: id=" + recordId);
            }
            if (record.getStatus() == MaintenanceStatus.COMPLETED
                    || record.getStatus() == MaintenanceStatus.CANCELLED) {
                throw new ValidationException("Maintenance record id=" + recordId
                        + " cannot be updated in status " + record.getStatus());
            }
            requireText(maintenanceType, "maintenanceType");
            if (scheduledDate == null) {
                throw new ValidationException("Scheduled maintenance date must not be null");
            }
            record.setMaintenanceType(maintenanceType.trim());
            record.setScheduledDate(scheduledDate);
            record.setWorkDescription(workDescription);
            persist("updateMaintenanceRecord[db]",
                    () -> database.getMaintenanceRecordProvider().saveRecord(record));
            log.info("updateMaintenanceRecord[1]: maintenance id={} updated", recordId);
            recordHistory("updateMaintenanceRecord", record);
            return record;
        } catch (RuntimeException ex) {
            recordHistory("updateMaintenanceRecord", record, HistoryStatus.FAULT);
            throw logAndRethrow("updateMaintenanceRecord[err]", ex);
        }
    }

    /**
     * Deletes a maintenance record.
     *
     * @param recordId maintenance record identifier
     * @return {@code true} when the record was deleted
     */
    public boolean deleteMaintenanceRecord(long recordId) {
        log.debug("deleteMaintenanceRecord[0]: recordId={}", recordId);
        MaintenanceRecord target = maintenanceRecords.get(recordId);
        try {
            if (target == null) {
                throw new EntityNotFoundException("Maintenance record not found: id=" + recordId);
            }
            maintenanceRecords.remove(recordId);
            persist("deleteMaintenanceRecord[db]",
                    () -> database.getMaintenanceRecordProvider().deleteRecord(recordId));
            log.info("deleteMaintenanceRecord[1]: maintenance id={} deleted", recordId);
            recordHistory("deleteMaintenanceRecord", target);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("deleteMaintenanceRecord", target, HistoryStatus.FAULT);
            throw logAndRethrow("deleteMaintenanceRecord[err]", ex);
        }
    }

    // ---------------------------------------------------------------------
    // Finance
    // ---------------------------------------------------------------------

    /**
     * Registers a financial transaction and updates the team balance.
     *
     * @param teamId      team identifier
     * @param transaction transaction data
     * @return saved transaction
     */
    public FinancialTransaction addFinancialTransaction(long teamId, FinancialTransaction transaction) {
        log.debug("addFinancialTransaction[0]: teamId={}, transaction={}", teamId, transaction);
        try {
            Team team = requireTeam(teamId);
            if (transaction == null) {
                throw new ValidationException("Financial transaction must not be null");
            }
            if (transaction.getTransactionDate() == null) {
                throw new ValidationException("Transaction date must not be null");
            }
            if (transaction.getType() == null) {
                throw new ValidationException("Transaction type must not be null");
            }
            if (transaction.getCategory() == null) {
                throw new ValidationException("Transaction category must not be null");
            }
            if (transaction.getAmount() <= 0) {
                throw new ValidationException("Transaction amount must be positive");
            }
            if (transaction.getSupplyOrderId() != null && !supplyOrders.containsKey(transaction.getSupplyOrderId())) {
                throw new EntityNotFoundException("Supply order not found: id=" + transaction.getSupplyOrderId());
            }
            transaction.setId(nextId());
            transaction.setTeamId(teamId);
            if (transaction.getCurrency() == null || transaction.getCurrency().isBlank()) {
                transaction.setCurrency(team.getBaseCurrency());
            }
            double signedAmount = transaction.getType() == TransactionType.INCOME
                    ? transaction.getAmount()
                    : -transaction.getAmount();
            team.setCurrentBalance(team.getCurrentBalance() + signedAmount);
            financialTransactions.put(transaction.getId(), transaction);
            persist("addFinancialTransaction[db]", () -> database.getFinancialTransactionProvider().saveRecord(transaction));
            persist("addFinancialTransaction[db-team]", () -> database.getTeamProvider().saveRecord(team));
            log.info("addFinancialTransaction[1]: transaction id={} {} {} {} for team id={}; balance={}",
                    transaction.getId(), transaction.getType(), transaction.getAmount(),
                    transaction.getCurrency(), teamId, team.getCurrentBalance());
            recordHistory("addFinancialTransaction", transaction);
            return transaction;
        } catch (RuntimeException ex) {
            recordHistory("addFinancialTransaction", transaction, HistoryStatus.FAULT);
            throw logAndRethrow("addFinancialTransaction[err]", ex);
        }
    }

    /**
     * Returns the current balance of a team.
     *
     * @param teamId team identifier
     * @return current balance
     */
    public double getTeamBalance(long teamId) {
        log.debug("getTeamBalance[0]: teamId={}", teamId);
        try {
            return requireTeam(teamId).getCurrentBalance();
        } catch (RuntimeException ex) {
            throw logAndRethrow("getTeamBalance[err]", ex);
        }
    }

    /**
     * Returns transactions of a team ordered by date.
     *
     * @param teamId team identifier
     * @return immutable transaction list
     */
    public List<FinancialTransaction> getTransactionsByTeam(long teamId) {
        log.debug("getTransactionsByTeam[0]: teamId={}", teamId);
        try {
            requireTeam(teamId);
            List<FinancialTransaction> result = financialTransactions.values().stream()
                    .filter(transaction -> Objects.equals(transaction.getTeamId(), teamId))
                    .sorted(Comparator.comparing(FinancialTransaction::getTransactionDate)
                            .thenComparing(FinancialTransaction::getId))
                    .collect(Collectors.toList());
            log.debug("getTransactionsByTeam[1]: found {} transactions", result.size());
            return Collections.unmodifiableList(result);
        } catch (RuntimeException ex) {
            throw logAndRethrow("getTransactionsByTeam[err]", ex);
        }
    }

    /**
     * Returns all financial transactions.
     *
     * @return immutable transaction list
     */
    public List<FinancialTransaction> getAllFinancialTransactions() {
        log.debug("getAllFinancialTransactions[0]: returning {} transactions", financialTransactions.size());
        return List.copyOf(financialTransactions.values());
    }

    /**
     * Finds a financial transaction by identifier.
     *
     * @param id transaction identifier
     * @return optional transaction
     */
    public Optional<FinancialTransaction> getFinancialTransactionById(long id) {
        Optional<FinancialTransaction> result = Optional.ofNullable(financialTransactions.get(id));
        log.debug("getFinancialTransactionById[0]: id={}, found={}", id, result.isPresent());
        return result;
    }

    /**
     * Updates a financial transaction and recalculates the owning team balance.
     *
     * @param transactionId transaction identifier
     * @param updatedData   new transaction data
     * @return updated transaction
     */
    public FinancialTransaction updateFinancialTransaction(long transactionId,
                                                           FinancialTransaction updatedData) {
        log.debug("updateFinancialTransaction[0]: transactionId={}", transactionId);
        try {
            FinancialTransaction existing = financialTransactions.get(transactionId);
            if (existing == null) {
                throw new EntityNotFoundException("Financial transaction not found: id=" + transactionId);
            }
            if (updatedData == null) {
                throw new ValidationException("Updated financial transaction must not be null");
            }
            Team team = requireTeam(existing.getTeamId());
            if (updatedData.getTransactionDate() == null) {
                throw new ValidationException("Transaction date must not be null");
            }
            if (updatedData.getType() == null) {
                throw new ValidationException("Transaction type must not be null");
            }
            if (updatedData.getCategory() == null) {
                throw new ValidationException("Transaction category must not be null");
            }
            if (updatedData.getAmount() <= 0) {
                throw new ValidationException("Transaction amount must be positive");
            }
            if (updatedData.getSupplyOrderId() != null
                    && !supplyOrders.containsKey(updatedData.getSupplyOrderId())) {
                throw new EntityNotFoundException("Supply order not found: id="
                        + updatedData.getSupplyOrderId());
            }
            updatedData.setId(existing.getId());
            updatedData.setTeamId(existing.getTeamId());
            if (updatedData.getCurrency() == null || updatedData.getCurrency().isBlank()) {
                updatedData.setCurrency(team.getBaseCurrency());
            }
            financialTransactions.put(transactionId, updatedData);
            team.setCurrentBalance(team.getCurrentBalance()
                    - signedAmount(existing) + signedAmount(updatedData));
            persist("updateFinancialTransaction[db]",
                    () -> database.getFinancialTransactionProvider().saveRecord(updatedData));
            persist("updateFinancialTransaction[db-team]",
                    () -> database.getTeamProvider().saveRecord(team));
            log.info("updateFinancialTransaction[1]: transaction id={} updated; team balance={}",
                    transactionId, team.getCurrentBalance());
            recordHistory("updateFinancialTransaction", updatedData);
            return updatedData;
        } catch (RuntimeException ex) {
            recordHistory("updateFinancialTransaction", updatedData, HistoryStatus.FAULT);
            throw logAndRethrow("updateFinancialTransaction[err]", ex);
        }
    }

    /**
     * Deletes a financial transaction and reverses its effect on the team balance.
     *
     * @param transactionId transaction identifier
     * @return {@code true} when the transaction was deleted
     */
    public boolean deleteFinancialTransaction(long transactionId) {
        log.debug("deleteFinancialTransaction[0]: transactionId={}", transactionId);
        FinancialTransaction target = financialTransactions.get(transactionId);
        try {
            if (target == null) {
                throw new EntityNotFoundException("Financial transaction not found: id=" + transactionId);
            }
            Team team = requireTeam(target.getTeamId());
            financialTransactions.remove(transactionId);
            team.setCurrentBalance(team.getCurrentBalance() - signedAmount(target));
            persist("deleteFinancialTransaction[db]",
                    () -> database.getFinancialTransactionProvider().deleteRecord(transactionId));
            persist("deleteFinancialTransaction[db-team]",
                    () -> database.getTeamProvider().saveRecord(team));
            log.info("deleteFinancialTransaction[1]: transaction id={} deleted; team balance={}",
                    transactionId, team.getCurrentBalance());
            recordHistory("deleteFinancialTransaction", target);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("deleteFinancialTransaction", target, HistoryStatus.FAULT);
            throw logAndRethrow("deleteFinancialTransaction[err]", ex);
        }
    }

    private double signedAmount(FinancialTransaction transaction) {
        return transaction.getType() == TransactionType.INCOME
                ? transaction.getAmount() : -transaction.getAmount();
    }

    // ---------------------------------------------------------------------
    // Logistics
    // ---------------------------------------------------------------------

    /**
     * Registers a supplier.
     *
     * @param supplier supplier data
     * @return saved supplier
     */
    public Supplier addSupplier(Supplier supplier) {
        log.debug("addSupplier[0]: supplier={}", supplier);
        try {
            if (supplier == null) {
                throw new ValidationException("Supplier must not be null");
            }
            requireText(supplier.getCompanyName(), "companyName");
            if (supplier.getSupplyCategory() == null) {
                throw new ValidationException("Supplier supply category must not be null");
            }
            supplier.setId(nextId());
            suppliers.put(supplier.getId(), supplier);
            persist("addSupplier[db]", () -> database.getSupplierProvider().saveRecord(supplier));
            log.info("addSupplier[1]: supplier '{}' registered with id={}",
                    supplier.getCompanyName(), supplier.getId());
            recordHistory("addSupplier", supplier);
            return supplier;
        } catch (RuntimeException ex) {
            recordHistory("addSupplier", supplier, HistoryStatus.FAULT);
            throw logAndRethrow("addSupplier[err]", ex);
        }
    }

    /**
     * Creates a supply order for a team from a supplier.
     *
     * @param teamId     team identifier
     * @param supplierId supplier identifier
     * @param order      order data
     * @return saved order
     */
    public SupplyOrder createSupplyOrder(long teamId, long supplierId, SupplyOrder order) {
        log.debug("createSupplyOrder[0]: teamId={}, supplierId={}", teamId, supplierId);
        try {
            Team team = requireTeam(teamId);
            Supplier supplier = suppliers.get(supplierId);
            if (supplier == null) {
                throw new EntityNotFoundException("Supplier not found: id=" + supplierId);
            }
            if (order == null) {
                throw new ValidationException("Supply order must not be null");
            }
            requireText(order.getOrderNumber(), "orderNumber");
            if (order.getCategory() == null) {
                throw new ValidationException("Supply order category must not be null");
            }
            if (order.getOrderDate() == null) {
                throw new ValidationException("Order date must not be null");
            }
            if (order.getExpectedDeliveryDate() == null
                    || order.getExpectedDeliveryDate().isBefore(order.getOrderDate())) {
                throw new ValidationException("Expected delivery date must not be earlier than order date");
            }
            if (order.getActualDeliveryDate() != null
                    && order.getActualDeliveryDate().isBefore(order.getOrderDate())) {
                throw new ValidationException("Actual delivery date must not be earlier than order date");
            }
            if (order.getQuantity() <= 0) {
                throw new ValidationException("Order quantity must be positive");
            }
            if (order.getUnitPrice() < 0) {
                throw new ValidationException("Order unit price must not be negative");
            }
            boolean orderNumberExists = supplyOrders.values().stream()
                    .anyMatch(existing -> existing.getOrderNumber().equalsIgnoreCase(order.getOrderNumber()));
            if (orderNumberExists) {
                throw new ValidationException("Supply order number already exists: " + order.getOrderNumber());
            }
            order.setId(nextId());
            order.setTeamId(team.getId());
            order.setSupplierId(supplier.getId());
            if (order.getStatus() == null) {
                order.setStatus(DeliveryStatus.PLANNED);
            }
            supplyOrders.put(order.getId(), order);
            persist("createSupplyOrder[db]", () -> database.getSupplyOrderProvider().saveRecord(order));
            log.info("createSupplyOrder[1]: order '{}' created with id={}, total={}",
                    order.getOrderNumber(), order.getId(), order.getTotalAmount());
            recordHistory("createSupplyOrder", order);
            return order;
        } catch (RuntimeException ex) {
            recordHistory("createSupplyOrder", order, HistoryStatus.FAULT);
            throw logAndRethrow("createSupplyOrder[err]", ex);
        }
    }

    /**
     * Finds a supply order by identifier.
     *
     * @param id supply order identifier
     * @return optional supply order
     */
    public Optional<SupplyOrder> getSupplyOrderById(long id) {
        Optional<SupplyOrder> result = Optional.ofNullable(supplyOrders.get(id));
        log.debug("getSupplyOrderById[0]: id={}, found={}", id, result.isPresent());
        return result;
    }

    /**
     * Returns all supply orders.
     *
     * @return immutable list of supply orders
     */
    public List<SupplyOrder> getAllSupplyOrders() {
        log.debug("getAllSupplyOrders[0]: returning {} orders", supplyOrders.size());
        return List.copyOf(supplyOrders.values());
    }

    /**
     * Updates an existing supply order while preserving its team and supplier.
     *
     * @param orderId     supply order identifier
     * @param updatedData new order data
     * @return updated supply order
     */
    public SupplyOrder updateSupplyOrder(long orderId, SupplyOrder updatedData) {
        log.debug("updateSupplyOrder[0]: orderId={}", orderId);
        try {
            SupplyOrder existing = supplyOrders.get(orderId);
            if (existing == null) {
                throw new EntityNotFoundException("Supply order not found: id=" + orderId);
            }
            if (updatedData == null) {
                throw new ValidationException("Updated supply order must not be null");
            }
            requireText(updatedData.getOrderNumber(), "orderNumber");
            if (updatedData.getCategory() == null) {
                throw new ValidationException("Supply order category must not be null");
            }
            if (updatedData.getOrderDate() == null) {
                throw new ValidationException("Order date must not be null");
            }
            if (updatedData.getExpectedDeliveryDate() == null
                    || updatedData.getExpectedDeliveryDate().isBefore(updatedData.getOrderDate())) {
                throw new ValidationException("Expected delivery date must not be earlier than order date");
            }
            if (updatedData.getActualDeliveryDate() != null
                    && updatedData.getActualDeliveryDate().isBefore(updatedData.getOrderDate())) {
                throw new ValidationException("Actual delivery date must not be earlier than order date");
            }
            if (updatedData.getQuantity() <= 0) {
                throw new ValidationException("Order quantity must be positive");
            }
            if (updatedData.getUnitPrice() < 0) {
                throw new ValidationException("Order unit price must not be negative");
            }
            boolean orderNumberExists = supplyOrders.values().stream()
                    .filter(order -> !Objects.equals(order.getId(), orderId))
                    .anyMatch(order -> order.getOrderNumber().equalsIgnoreCase(updatedData.getOrderNumber()));
            if (orderNumberExists) {
                throw new ValidationException("Supply order number already exists: "
                        + updatedData.getOrderNumber());
            }
            updatedData.setId(existing.getId());
            updatedData.setTeamId(existing.getTeamId());
            updatedData.setSupplierId(existing.getSupplierId());
            if (updatedData.getStatus() == null) {
                updatedData.setStatus(existing.getStatus());
            }
            supplyOrders.put(orderId, updatedData);
            persist("updateSupplyOrder[db]", () -> database.getSupplyOrderProvider().saveRecord(updatedData));
            log.info("updateSupplyOrder[1]: supply order id={} updated", orderId);
            recordHistory("updateSupplyOrder", updatedData);
            return updatedData;
        } catch (RuntimeException ex) {
            recordHistory("updateSupplyOrder", updatedData, HistoryStatus.FAULT);
            throw logAndRethrow("updateSupplyOrder[err]", ex);
        }
    }

    /**
     * Deletes a supply order and detaches transactions and tire sets referencing it.
     *
     * @param orderId supply order identifier
     * @return {@code true} when the order was deleted
     */
    public boolean deleteSupplyOrder(long orderId) {
        log.debug("deleteSupplyOrder[0]: orderId={}", orderId);
        SupplyOrder target = supplyOrders.get(orderId);
        try {
            if (target == null) {
                throw new EntityNotFoundException("Supply order not found: id=" + orderId);
            }
            financialTransactions.values().forEach(transaction -> {
                if (Objects.equals(transaction.getSupplyOrderId(), orderId)) {
                    transaction.setSupplyOrderId(null);
                }
            });
            tireSets.values().forEach(tireSet -> {
                if (Objects.equals(tireSet.getSupplyOrderId(), orderId)) {
                    tireSet.setSupplyOrderId(null);
                }
            });
            supplyOrders.remove(orderId);
            persist("deleteSupplyOrder[db]", () -> database.getSupplyOrderProvider().deleteRecord(orderId));
            log.info("deleteSupplyOrder[1]: supply order id={} deleted", orderId);
            recordHistory("deleteSupplyOrder", target);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("deleteSupplyOrder", target, HistoryStatus.FAULT);
            throw logAndRethrow("deleteSupplyOrder[err]", ex);
        }
    }

    /**
     * Returns all suppliers.
     *
     * @return immutable list of suppliers
     */
    public List<Supplier> getAllSuppliers() {
        log.debug("getAllSuppliers[0]: returning {} suppliers", suppliers.size());
        return List.copyOf(suppliers.values());
    }

    /**
     * Finds a supplier by identifier.
     *
     * @param id supplier identifier
     * @return optional supplier
     */
    public Optional<Supplier> getSupplierById(long id) {
        Optional<Supplier> result = Optional.ofNullable(suppliers.get(id));
        log.debug("getSupplierById[0]: id={}, found={}", id, result.isPresent());
        return result;
    }

    /**
     * Updates an existing supplier.
     *
     * @param supplierId  supplier identifier
     * @param updatedData new supplier data
     * @return updated supplier
     */
    public Supplier updateSupplier(long supplierId, Supplier updatedData) {
        log.debug("updateSupplier[0]: supplierId={}", supplierId);
        try {
            Supplier existing = suppliers.get(supplierId);
            if (existing == null) {
                throw new EntityNotFoundException("Supplier not found: id=" + supplierId);
            }
            if (updatedData == null) {
                throw new ValidationException("Updated supplier must not be null");
            }
            requireText(updatedData.getCompanyName(), "companyName");
            if (updatedData.getSupplyCategory() == null) {
                throw new ValidationException("Supplier supply category must not be null");
            }
            updatedData.setId(existing.getId());
            suppliers.put(supplierId, updatedData);
            persist("updateSupplier[db]", () -> database.getSupplierProvider().saveRecord(updatedData));
            log.info("updateSupplier[1]: supplier id={} updated", supplierId);
            recordHistory("updateSupplier", updatedData);
            return updatedData;
        } catch (RuntimeException ex) {
            recordHistory("updateSupplier", updatedData, HistoryStatus.FAULT);
            throw logAndRethrow("updateSupplier[err]", ex);
        }
    }

    /**
     * Deletes a supplier and cascades deletion of its supply orders, detaching
     * transactions and tire sets that referenced those orders.
     *
     * @param supplierId supplier identifier
     * @return {@code true} when the supplier was deleted
     */
    public boolean deleteSupplier(long supplierId) {
        log.debug("deleteSupplier[0]: supplierId={}", supplierId);
        Supplier target = suppliers.get(supplierId);
        try {
            Supplier existing = suppliers.get(supplierId);
            if (existing == null) {
                throw new EntityNotFoundException("Supplier not found: id=" + supplierId);
            }
            Set<Long> orderIds = supplyOrders.values().stream()
                    .filter(order -> Objects.equals(order.getSupplierId(), supplierId))
                    .map(SupplyOrder::getId)
                    .collect(Collectors.toSet());
            financialTransactions.values().forEach(transaction -> {
                if (orderIds.contains(transaction.getSupplyOrderId())) {
                    transaction.setSupplyOrderId(null);
                }
            });
            tireSets.values().forEach(tireSet -> {
                if (orderIds.contains(tireSet.getSupplyOrderId())) {
                    tireSet.setSupplyOrderId(null);
                }
            });
            supplyOrders.keySet().removeAll(orderIds);
            suppliers.remove(supplierId);
            persist("deleteSupplier[db]", () -> database.getSupplierProvider().deleteRecord(supplierId));
            log.info("deleteSupplier[1]: supplier id={} deleted", supplierId);
            recordHistory("deleteSupplier", existing);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("deleteSupplier", target, HistoryStatus.FAULT);
            throw logAndRethrow("deleteSupplier[err]", ex);
        }
    }

    /**
     * Registers a logistics transport for a team and, optionally, a race.
     *
     * @param teamId    team identifier
     * @param raceId    race identifier, may be {@code null}
     * @param transport transport data
     * @return saved transport
     */
    public LogisticsTransport addLogisticsTransport(long teamId, Long raceId, LogisticsTransport transport) {
        log.debug("addLogisticsTransport[0]: teamId={}, raceId={}", teamId, raceId);
        try {
            Team team = requireTeam(teamId);
            if (raceId != null) {
                requireRace(raceId);
            }
            if (transport == null) {
                throw new ValidationException("Logistics transport must not be null");
            }
            if (transport.getTransportType() == null) {
                throw new ValidationException("Transport type must not be null");
            }
            requireText(transport.getDepartureLocation(), "departureLocation");
            requireText(transport.getDestinationLocation(), "destinationLocation");
            if (transport.getDepartureDate() == null) {
                throw new ValidationException("Departure date must not be null");
            }
            if (transport.getArrivalDate() != null
                    && transport.getArrivalDate().isBefore(transport.getDepartureDate())) {
                throw new ValidationException("Arrival date must not be earlier than departure date");
            }
            if (transport.getPassengersCount() < 0) {
                throw new ValidationException("Passengers count must not be negative");
            }
            transport.setId(nextId());
            transport.setTeamId(team.getId());
            transport.setRaceId(raceId);
            if (transport.getStatus() == null) {
                transport.setStatus(DeliveryStatus.PLANNED);
            }
            logisticsTransports.put(transport.getId(), transport);
            persist("addLogisticsTransport[db]",
                    () -> database.getLogisticsTransportProvider().saveRecord(transport));
            log.info("addLogisticsTransport[1]: transport id={} ({}) registered for team '{}'",
                    transport.getId(), transport.getTransportType(), team.getName());
            recordHistory("addLogisticsTransport", transport);
            return transport;
        } catch (RuntimeException ex) {
            recordHistory("addLogisticsTransport", transport, HistoryStatus.FAULT);
            throw logAndRethrow("addLogisticsTransport[err]", ex);
        }
    }

    /**
     * Returns all logistics transports.
     *
     * @return immutable transport list
     */
    public List<LogisticsTransport> getAllLogisticsTransports() {
        log.debug("getAllLogisticsTransports[0]: returning {} transports", logisticsTransports.size());
        return List.copyOf(logisticsTransports.values());
    }

    /**
     * Finds a logistics transport by identifier.
     *
     * @param id transport identifier
     * @return optional transport
     */
    public Optional<LogisticsTransport> getLogisticsTransportById(long id) {
        Optional<LogisticsTransport> result = Optional.ofNullable(logisticsTransports.get(id));
        log.debug("getLogisticsTransportById[0]: id={}, found={}", id, result.isPresent());
        return result;
    }

    /**
     * Updates an existing logistics transport while preserving its team and race links.
     *
     * @param transportId transport identifier
     * @param updatedData new transport data
     * @return updated transport
     */
    public LogisticsTransport updateLogisticsTransport(long transportId, LogisticsTransport updatedData) {
        log.debug("updateLogisticsTransport[0]: transportId={}", transportId);
        try {
            LogisticsTransport existing = logisticsTransports.get(transportId);
            if (existing == null) {
                throw new EntityNotFoundException("Logistics transport not found: id=" + transportId);
            }
            if (updatedData == null) {
                throw new ValidationException("Updated logistics transport must not be null");
            }
            if (updatedData.getTransportType() == null) {
                throw new ValidationException("Transport type must not be null");
            }
            requireText(updatedData.getDepartureLocation(), "departureLocation");
            requireText(updatedData.getDestinationLocation(), "destinationLocation");
            if (updatedData.getDepartureDate() == null) {
                throw new ValidationException("Departure date must not be null");
            }
            if (updatedData.getArrivalDate() != null
                    && updatedData.getArrivalDate().isBefore(updatedData.getDepartureDate())) {
                throw new ValidationException("Arrival date must not be earlier than departure date");
            }
            if (updatedData.getPassengersCount() < 0) {
                throw new ValidationException("Passengers count must not be negative");
            }
            updatedData.setId(existing.getId());
            updatedData.setTeamId(existing.getTeamId());
            updatedData.setRaceId(existing.getRaceId());
            if (updatedData.getStatus() == null) {
                updatedData.setStatus(existing.getStatus());
            }
            logisticsTransports.put(transportId, updatedData);
            persist("updateLogisticsTransport[db]",
                    () -> database.getLogisticsTransportProvider().saveRecord(updatedData));
            log.info("updateLogisticsTransport[1]: transport id={} updated", transportId);
            recordHistory("updateLogisticsTransport", updatedData);
            return updatedData;
        } catch (RuntimeException ex) {
            recordHistory("updateLogisticsTransport", updatedData, HistoryStatus.FAULT);
            throw logAndRethrow("updateLogisticsTransport[err]", ex);
        }
    }

    /**
     * Deletes a logistics transport.
     *
     * @param transportId transport identifier
     * @return {@code true} when the transport was deleted
     */
    public boolean deleteLogisticsTransport(long transportId) {
        log.debug("deleteLogisticsTransport[0]: transportId={}", transportId);
        LogisticsTransport target = logisticsTransports.get(transportId);
        try {
            if (target == null) {
                throw new EntityNotFoundException("Logistics transport not found: id=" + transportId);
            }
            logisticsTransports.remove(transportId);
            persist("deleteLogisticsTransport[db]",
                    () -> database.getLogisticsTransportProvider().deleteRecord(transportId));
            log.info("deleteLogisticsTransport[1]: transport id={} deleted", transportId);
            recordHistory("deleteLogisticsTransport", target);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("deleteLogisticsTransport", target, HistoryStatus.FAULT);
            throw logAndRethrow("deleteLogisticsTransport[err]", ex);
        }
    }

    // ---------------------------------------------------------------------
    // Tires
    // ---------------------------------------------------------------------

    /**
     * Registers a tire set.
     *
     * @param supplyOrderId optional supply order identifier
     * @param tireSet       tire set data
     * @return saved tire set
     */
    public TireSet addTireSet(Long supplyOrderId, TireSet tireSet) {
        log.debug("addTireSet[0]: supplyOrderId={}, tireSet={}", supplyOrderId, tireSet);
        try {
            if (tireSet == null) {
                throw new ValidationException("Tire set must not be null");
            }
            requireText(tireSet.getSetCode(), "setCode");
            if (tireSet.getCompound() == null) {
                throw new ValidationException("Tire compound must not be null");
            }
            if (tireSet.getReceivedDate() == null) {
                throw new ValidationException("Tire set received date must not be null");
            }
            if (tireSet.getWearPercent() < 0 || tireSet.getWearPercent() > 100) {
                throw new ValidationException("Tire wear percent must be between 0 and 100");
            }
            if (tireSet.getTreadDepthMm() < 0) {
                throw new ValidationException("Tread depth must not be negative");
            }
            if (tireSet.getHeatCyclesCount() < 0) {
                throw new ValidationException("Heat cycles count must not be negative");
            }
            if (tireSet.getTotalMileageKm() < 0) {
                throw new ValidationException("Tire mileage must not be negative");
            }
            boolean codeExists = tireSets.values().stream()
                    .anyMatch(existing -> existing.getSetCode().equalsIgnoreCase(tireSet.getSetCode()));
            if (codeExists) {
                throw new ValidationException("Tire set code already exists: " + tireSet.getSetCode());
            }
            if (supplyOrderId != null && !supplyOrders.containsKey(supplyOrderId)) {
                throw new EntityNotFoundException("Supply order not found: id=" + supplyOrderId);
            }
            if (tireSet.getCarId() != null) {
                requireCar(tireSet.getCarId());
            }
            tireSet.setId(nextId());
            tireSet.setSupplyOrderId(supplyOrderId);
            if (tireSet.getStatus() == null) {
                tireSet.setStatus(TireSetStatus.NEW);
            }
            if (tireSet.getMaintenanceRecordIds() == null) {
                tireSet.setMaintenanceRecordIds(new java.util.ArrayList<>());
            }
            tireSets.put(tireSet.getId(), tireSet);
            persist("addTireSet[db]", () -> database.getTireSetProvider().saveRecord(tireSet));
            log.info("addTireSet[1]: tire set '{}' registered with id={}", tireSet.getSetCode(), tireSet.getId());
            recordHistory("addTireSet", tireSet);
            return tireSet;
        } catch (RuntimeException ex) {
            recordHistory("addTireSet", tireSet, HistoryStatus.FAULT);
            throw logAndRethrow("addTireSet[err]", ex);
        }
    }

    /**
     * Assigns a tire set to a car.
     *
     * @param tireSetId tire set identifier
     * @param carId     car identifier
     * @return updated tire set
     */
    public TireSet assignTireSetToCar(long tireSetId, long carId) {
        log.debug("assignTireSetToCar[0]: tireSetId={}, carId={}", tireSetId, carId);
        try {
            TireSet tireSet = requireTireSet(tireSetId);
            Car car = requireCar(carId);
            if (car.getStatus() == CarStatus.DECOMMISSIONED) {
                throw new ValidationException("Cannot assign tires to decommissioned car id=" + carId);
            }
            if (tireSet.getStatus() == TireSetStatus.DISCARDED) {
                throw new ValidationException("Cannot assign discarded tire set id=" + tireSetId);
            }
            tireSet.setCarId(carId);
            persist("assignTireSetToCar[db]", () -> database.getTireSetProvider().saveRecord(tireSet));
            log.info("assignTireSetToCar[1]: tire set id={} assigned to car id={}", tireSetId, carId);
            recordHistory("assignTireSetToCar", tireSet);
            return tireSet;
        } catch (RuntimeException ex) {
            recordHistory("assignTireSetToCar", tireSets.get(tireSetId), HistoryStatus.FAULT);
            throw logAndRethrow("assignTireSetToCar[err]", ex);
        }
    }

    /**
     * Finds a tire set by identifier.
     *
     * @param id tire set identifier
     * @return optional tire set
     */
    public Optional<TireSet> getTireSetById(long id) {
        Optional<TireSet> result = Optional.ofNullable(tireSets.get(id));
        log.debug("getTireSetById[0]: id={}, found={}", id, result.isPresent());
        return result;
    }

    /**
     * Returns all tire sets.
     *
     * @return immutable tire set list
     */
    public List<TireSet> getAllTireSets() {
        log.debug("getAllTireSets[0]: returning {} tire sets", tireSets.size());
        return List.copyOf(tireSets.values());
    }

    /**
     * Updates an existing tire set while preserving its supply order link.
     *
     * @param tireSetId   tire set identifier
     * @param updatedData new tire set data
     * @return updated tire set
     */
    public TireSet updateTireSet(long tireSetId, TireSet updatedData) {
        log.debug("updateTireSet[0]: tireSetId={}", tireSetId);
        try {
            TireSet existing = requireTireSet(tireSetId);
            if (updatedData == null) {
                throw new ValidationException("Updated tire set must not be null");
            }
            requireText(updatedData.getSetCode(), "setCode");
            if (updatedData.getCompound() == null) {
                throw new ValidationException("Tire compound must not be null");
            }
            if (updatedData.getReceivedDate() == null) {
                throw new ValidationException("Tire set received date must not be null");
            }
            if (updatedData.getWearPercent() < 0 || updatedData.getWearPercent() > 100) {
                throw new ValidationException("Tire wear percent must be between 0 and 100");
            }
            if (updatedData.getTreadDepthMm() < 0) {
                throw new ValidationException("Tread depth must not be negative");
            }
            if (updatedData.getHeatCyclesCount() < 0) {
                throw new ValidationException("Heat cycles count must not be negative");
            }
            if (updatedData.getTotalMileageKm() < 0) {
                throw new ValidationException("Tire mileage must not be negative");
            }
            boolean codeExists = tireSets.values().stream()
                    .filter(tireSet -> !Objects.equals(tireSet.getId(), tireSetId))
                    .anyMatch(tireSet -> tireSet.getSetCode().equalsIgnoreCase(updatedData.getSetCode()));
            if (codeExists) {
                throw new ValidationException("Tire set code already exists: " + updatedData.getSetCode());
            }
            if (updatedData.getCarId() != null) {
                requireCar(updatedData.getCarId());
            }
            updatedData.setId(existing.getId());
            updatedData.setSupplyOrderId(existing.getSupplyOrderId());
            if (updatedData.getStatus() == null) {
                updatedData.setStatus(existing.getStatus());
            }
            if (updatedData.getMaintenanceRecordIds() == null) {
                updatedData.setMaintenanceRecordIds(new ArrayList<>(existing.getMaintenanceRecordIds()));
            }
            tireSets.put(tireSetId, updatedData);
            persist("updateTireSet[db]", () -> database.getTireSetProvider().saveRecord(updatedData));
            log.info("updateTireSet[1]: tire set id={} updated", tireSetId);
            recordHistory("updateTireSet", updatedData);
            return updatedData;
        } catch (RuntimeException ex) {
            recordHistory("updateTireSet", updatedData, HistoryStatus.FAULT);
            throw logAndRethrow("updateTireSet[err]", ex);
        }
    }

    /**
     * Deletes a tire set together with its usage records.
     *
     * @param tireSetId tire set identifier
     * @return {@code true} when the tire set was deleted
     */
    public boolean deleteTireSet(long tireSetId) {
        log.debug("deleteTireSet[0]: tireSetId={}", tireSetId);
        TireSet target = tireSets.get(tireSetId);
        try {
            TireSet existing = requireTireSet(tireSetId);
            tireUsageRecords.entrySet().removeIf(
                    entry -> Objects.equals(entry.getValue().getTireSetId(), tireSetId));
            tireSets.remove(tireSetId);
            persist("deleteTireSet[db]", () -> database.getTireSetProvider().deleteRecord(tireSetId));
            log.info("deleteTireSet[1]: tire set id={} deleted", tireSetId);
            recordHistory("deleteTireSet", existing);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("deleteTireSet", target, HistoryStatus.FAULT);
            throw logAndRethrow("deleteTireSet[err]", ex);
        }
    }

    /**
     * Records tire usage for a stint and updates tire wear, heat cycles and mileage.
     *
     * @param tireSetId  tire set identifier
     * @param raceEntryId optional race entry identifier
     * @param usage      tire usage data
     * @return saved usage record
     */
    public TireUsageRecord recordTireUsage(long tireSetId, Long raceEntryId, TireUsageRecord usage) {
        log.debug("recordTireUsage[0]: tireSetId={}, raceEntryId={}", tireSetId, raceEntryId);
        try {
            TireSet tireSet = requireTireSet(tireSetId);
            if (tireSet.getStatus() == TireSetStatus.DISCARDED) {
                throw new ValidationException("Tire set id=" + tireSetId + " is discarded");
            }
            if (usage == null) {
                throw new ValidationException("Tire usage record must not be null");
            }
            if (usage.getSessionType() == null) {
                throw new ValidationException("Session type must not be null");
            }
            if (usage.getUsageDate() == null) {
                throw new ValidationException("Usage date must not be null");
            }
            if (usage.getStintOrder() <= 0) {
                throw new ValidationException("Stint order must be positive");
            }
            if (usage.getLapsCompleted() < 0 || usage.getDistanceKm() < 0) {
                throw new ValidationException("Laps and distance must not be negative");
            }
            if (usage.getWearBeforePercent() < 0 || usage.getWearBeforePercent() > 100
                    || usage.getWearAfterPercent() < 0 || usage.getWearAfterPercent() > 100) {
                throw new ValidationException("Tire wear percent must be between 0 and 100");
            }
            if (usage.getWearAfterPercent() < usage.getWearBeforePercent()) {
                throw new ValidationException("Tire wear after stint cannot be less than before stint");
            }
            if (usage.getHeatCyclesAdded() < 0) {
                throw new ValidationException("Heat cycles added must not be negative");
            }
            if (raceEntryId != null) {
                if (!raceEntries.containsKey(raceEntryId)) {
                    throw new EntityNotFoundException("Race entry not found: id=" + raceEntryId);
                }
                boolean stintExists = tireUsageRecords.values().stream()
                        .anyMatch(existing -> Objects.equals(existing.getRaceEntryId(), raceEntryId)
                                && existing.getStintOrder() == usage.getStintOrder());
                if (stintExists) {
                    throw new ValidationException("Stint " + usage.getStintOrder()
                            + " for race entry id=" + raceEntryId + " is already recorded");
                }
            }
            usage.setId(nextId());
            usage.setTireSetId(tireSetId);
            usage.setRaceEntryId(raceEntryId);
            tireUsageRecords.put(usage.getId(), usage);

            tireSet.setWearPercent(Math.max(tireSet.getWearPercent(), usage.getWearAfterPercent()));
            tireSet.setHeatCyclesCount(tireSet.getHeatCyclesCount() + usage.getHeatCyclesAdded());
            tireSet.setTotalMileageKm(tireSet.getTotalMileageKm() + usage.getDistanceKm());
            if (usage.getWearAfterPercent() >= 100) {
                tireSet.setStatus(TireSetStatus.DISCARDED);
            } else if (tireSet.getStatus() == TireSetStatus.NEW) {
                tireSet.setStatus(TireSetStatus.IN_USE);
            }
            persist("recordTireUsage[db]", () -> database.getTireUsageRecordProvider().saveRecord(usage));
            persist("recordTireUsage[db-tire]", () -> database.getTireSetProvider().saveRecord(tireSet));
            log.info("recordTireUsage[1]: usage id={} recorded for tire set id={}, wear={}%, status={}",
                    usage.getId(), tireSetId, tireSet.getWearPercent(), tireSet.getStatus());
            recordHistory("recordTireUsage", usage);
            return usage;
        } catch (RuntimeException ex) {
            recordHistory("recordTireUsage", usage, HistoryStatus.FAULT);
            throw logAndRethrow("recordTireUsage[err]", ex);
        }
    }

    /**
     * Returns usage records of a tire set.
     *
     * @param tireSetId tire set identifier
     * @return immutable usage list
     */
    public List<TireUsageRecord> getTireUsages(long tireSetId) {
        log.debug("getTireUsages[0]: tireSetId={}", tireSetId);
        try {
            requireTireSet(tireSetId);
            List<TireUsageRecord> result = tireUsageRecords.values().stream()
                    .filter(usage -> Objects.equals(usage.getTireSetId(), tireSetId))
                    .sorted(Comparator.comparing(TireUsageRecord::getUsageDate)
                            .thenComparing(TireUsageRecord::getStintOrder))
                    .collect(Collectors.toList());
            log.debug("getTireUsages[1]: found {} records", result.size());
            return Collections.unmodifiableList(result);
        } catch (RuntimeException ex) {
            throw logAndRethrow("getTireUsages[err]", ex);
        }
    }

    /**
     * Returns all tire usage records.
     *
     * @return immutable usage list
     */
    public List<TireUsageRecord> getAllTireUsages() {
        log.debug("getAllTireUsages[0]: returning {} records", tireUsageRecords.size());
        return List.copyOf(tireUsageRecords.values());
    }

    /**
     * Finds a tire usage record by identifier.
     *
     * @param id usage record identifier
     * @return optional usage record
     */
    public Optional<TireUsageRecord> getTireUsageById(long id) {
        Optional<TireUsageRecord> result = Optional.ofNullable(tireUsageRecords.get(id));
        log.debug("getTireUsageById[0]: id={}, found={}", id, result.isPresent());
        return result;
    }

    /**
     * Updates a tire usage record and recalculates aggregate tire set metrics.
     *
     * @param usageId     usage record identifier
     * @param updatedData new usage data
     * @return updated usage record
     */
    public TireUsageRecord updateTireUsage(long usageId, TireUsageRecord updatedData) {
        log.debug("updateTireUsage[0]: usageId={}", usageId);
        try {
            TireUsageRecord existing = tireUsageRecords.get(usageId);
            if (existing == null) {
                throw new EntityNotFoundException("Tire usage record not found: id=" + usageId);
            }
            if (updatedData == null) {
                throw new ValidationException("Updated tire usage record must not be null");
            }
            TireSet tireSet = requireTireSet(existing.getTireSetId());
            if (updatedData.getSessionType() == null) {
                throw new ValidationException("Session type must not be null");
            }
            if (updatedData.getUsageDate() == null) {
                throw new ValidationException("Usage date must not be null");
            }
            if (updatedData.getStintOrder() <= 0) {
                throw new ValidationException("Stint order must be positive");
            }
            if (updatedData.getLapsCompleted() < 0 || updatedData.getDistanceKm() < 0) {
                throw new ValidationException("Laps and distance must not be negative");
            }
            if (updatedData.getWearBeforePercent() < 0 || updatedData.getWearBeforePercent() > 100
                    || updatedData.getWearAfterPercent() < 0 || updatedData.getWearAfterPercent() > 100) {
                throw new ValidationException("Tire wear percent must be between 0 and 100");
            }
            if (updatedData.getWearAfterPercent() < updatedData.getWearBeforePercent()) {
                throw new ValidationException("Tire wear after stint cannot be less than before stint");
            }
            if (updatedData.getHeatCyclesAdded() < 0) {
                throw new ValidationException("Heat cycles added must not be negative");
            }
            final Long raceEntryId = updatedData.getRaceEntryId() == null
                    ? existing.getRaceEntryId() : updatedData.getRaceEntryId();
            if (raceEntryId != null) {
                if (!raceEntries.containsKey(raceEntryId)) {
                    throw new EntityNotFoundException("Race entry not found: id=" + raceEntryId);
                }
                boolean stintExists = tireUsageRecords.values().stream()
                        .filter(usage -> !Objects.equals(usage.getId(), usageId))
                        .anyMatch(usage -> Objects.equals(usage.getRaceEntryId(), raceEntryId)
                                && usage.getStintOrder() == updatedData.getStintOrder());
                if (stintExists) {
                    throw new ValidationException("Stint " + updatedData.getStintOrder()
                            + " for race entry id=" + raceEntryId + " is already recorded");
                }
            }
            updatedData.setId(existing.getId());
            updatedData.setTireSetId(existing.getTireSetId());
            updatedData.setRaceEntryId(raceEntryId);
            tireUsageRecords.put(usageId, updatedData);
            recalculateTireSet(tireSet);
            persist("updateTireUsage[db]", () -> database.getTireUsageRecordProvider().saveRecord(updatedData));
            persist("updateTireUsage[db-tire]", () -> database.getTireSetProvider().saveRecord(tireSet));
            log.info("updateTireUsage[1]: usage id={} updated; tire set id={} wear={}%",
                    usageId, tireSet.getId(), tireSet.getWearPercent());
            recordHistory("updateTireUsage", updatedData);
            return updatedData;
        } catch (RuntimeException ex) {
            recordHistory("updateTireUsage", updatedData, HistoryStatus.FAULT);
            throw logAndRethrow("updateTireUsage[err]", ex);
        }
    }

    /**
     * Deletes a tire usage record and recalculates aggregate tire set metrics.
     *
     * @param usageId usage record identifier
     * @return {@code true} when the record was deleted
     */
    public boolean deleteTireUsage(long usageId) {
        log.debug("deleteTireUsage[0]: usageId={}", usageId);
        TireUsageRecord target = tireUsageRecords.get(usageId);
        try {
            if (target == null) {
                throw new EntityNotFoundException("Tire usage record not found: id=" + usageId);
            }
            TireSet tireSet = requireTireSet(target.getTireSetId());
            tireUsageRecords.remove(usageId);
            recalculateTireSet(tireSet);
            persist("deleteTireUsage[db]", () -> database.getTireUsageRecordProvider().deleteRecord(usageId));
            persist("deleteTireUsage[db-tire]", () -> database.getTireSetProvider().saveRecord(tireSet));
            log.info("deleteTireUsage[1]: usage id={} deleted; tire set id={} wear={}%",
                    usageId, tireSet.getId(), tireSet.getWearPercent());
            recordHistory("deleteTireUsage", target);
            return true;
        } catch (RuntimeException ex) {
            recordHistory("deleteTireUsage", target, HistoryStatus.FAULT);
            throw logAndRethrow("deleteTireUsage[err]", ex);
        }
    }

    private void recalculateTireSet(TireSet tireSet) {
        List<TireUsageRecord> usages = tireUsageRecords.values().stream()
                .filter(usage -> Objects.equals(usage.getTireSetId(), tireSet.getId()))
                .collect(Collectors.toList());
        double maxWear = usages.stream()
                .mapToDouble(TireUsageRecord::getWearAfterPercent)
                .max()
                .orElse(0.0);
        int heatCycles = usages.stream().mapToInt(TireUsageRecord::getHeatCyclesAdded).sum();
        double mileage = usages.stream().mapToDouble(TireUsageRecord::getDistanceKm).sum();
        tireSet.setWearPercent(maxWear);
        tireSet.setHeatCyclesCount(heatCycles);
        tireSet.setTotalMileageKm(mileage);
        if (maxWear >= 100.0) {
            tireSet.setStatus(TireSetStatus.DISCARDED);
        } else if (usages.isEmpty()) {
            if (tireSet.getStatus() == TireSetStatus.IN_USE) {
                tireSet.setStatus(TireSetStatus.NEW);
            }
        } else if (tireSet.getStatus() == TireSetStatus.NEW) {
            tireSet.setStatus(TireSetStatus.IN_USE);
        }
    }

    // ---------------------------------------------------------------------
    // Analytics
    // ---------------------------------------------------------------------

    /**
     * Calculates total costs associated with a car: repair costs and tire supply orders.
     *
     * @param carId car identifier
     * @return total cost of the car
     */
    public double calculateTotalCarCosts(long carId) {
        log.debug("calculateTotalCarCosts[0]: carId={}", carId);
        try {
            requireCar(carId);
            double repairCost = repairCostsByCar.getOrDefault(carId, 0.0);
            Set<Long> orderIds = tireSets.values().stream()
                    .filter(tireSet -> Objects.equals(tireSet.getCarId(), carId))
                    .map(TireSet::getSupplyOrderId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            double tiresCost = orderIds.stream()
                    .map(supplyOrders::get)
                    .filter(Objects::nonNull)
                    .mapToDouble(SupplyOrder::getTotalAmount)
                    .sum();
            double total = repairCost + tiresCost;
            log.debug("calculateTotalCarCosts[1]: carId={} repair={}, tires={}, total={}",
                    carId, repairCost, tiresCost, total);
            return total;
        } catch (RuntimeException ex) {
            throw logAndRethrow("calculateTotalCarCosts[err]", ex);
        }
    }

    /**
     * Builds driver performance statistics.
     *
     * @param driverId driver identifier
     * @return ordered map with driver performance metrics
     */
    public Map<String, Object> buildDriverPerformanceReport(long driverId) {
        log.debug("buildDriverPerformanceReport[0]: driverId={}", driverId);
        try {
            TeamMember member = requireMember(driverId);
            if (!(member instanceof Driver driver)) {
                throw new ValidationException("Member id=" + driverId + " is not a driver");
            }
            List<RaceEntry> entries = raceEntries.values().stream()
                    .filter(entry -> Objects.equals(entry.getDriverId(), driverId))
                    .collect(Collectors.toList());
            long finishedRaces = entries.stream().filter(RaceEntry::isFinished).count();
            long dnfCount = entries.stream().filter(entry -> !entry.isFinished()
                    && entry.getDnfReason() != null).count();
            long wins = entries.stream()
                    .filter(entry -> entry.isFinished() && entry.getFinishPosition() == 1)
                    .count();
            long podiums = entries.stream()
                    .filter(entry -> entry.isFinished() && entry.getFinishPosition() >= 1
                            && entry.getFinishPosition() <= 3)
                    .count();
            int totalPoints = entries.stream().mapToInt(RaceEntry::getPointsEarned).sum();
            OptionalDouble averageFinish = entries.stream()
                    .filter(RaceEntry::isFinished)
                    .mapToInt(RaceEntry::getFinishPosition)
                    .average();
            Map<String, Object> report = new LinkedHashMap<>();
            report.put("driverId", driver.getId());
            report.put("driverName", driver.getFirstName() + " " + driver.getLastName());
            report.put("races", entries.size());
            report.put("finishedRaces", finishedRaces);
            report.put("dnfCount", dnfCount);
            report.put("wins", wins);
            report.put("podiums", podiums);
            report.put("totalPoints", totalPoints);
            report.put("averageFinishPosition", averageFinish.orElse(0.0));
            log.debug("buildDriverPerformanceReport[1]: report={}", report);
            return Collections.unmodifiableMap(report);
        } catch (RuntimeException ex) {
            throw logAndRethrow("buildDriverPerformanceReport[err]", ex);
        }
    }

    /**
     * Builds a consolidated analytical report for a team.
     *
     * @param teamId team identifier
     * @return human-readable analytical report
     */
    public String buildAnalyticsReport(long teamId) {
        log.debug("buildAnalyticsReport[0]: teamId={}", teamId);
        try {
            Team team = requireTeam(teamId);
            List<Car> teamCars = cars.values().stream()
                    .filter(car -> Objects.equals(car.getTeamId(), teamId))
                    .collect(Collectors.toList());
            double totalCarCosts = teamCars.stream()
                    .mapToDouble(car -> calculateTotalCarCosts(car.getId()))
                    .sum();
            List<Driver> teamDrivers = members.values().stream()
                    .filter(member -> Objects.equals(member.getTeamId(), teamId))
                    .filter(Driver.class::isInstance)
                    .map(Driver.class::cast)
                    .collect(Collectors.toList());
            StringBuilder report = new StringBuilder();
            report.append("Team analytics report").append(System.lineSeparator());
            report.append("Team: ").append(team.getName()).append(" (id=").append(team.getId()).append(")")
                    .append(System.lineSeparator());
            report.append("Balance: ").append(team.getCurrentBalance()).append(' ')
                    .append(team.getBaseCurrency()).append(" / budget ")
                    .append(team.getSeasonBudgetLimit()).append(System.lineSeparator());
            report.append("Cars: ").append(teamCars.size())
                    .append(", total car costs: ").append(totalCarCosts).append(System.lineSeparator());
            for (Driver driver : teamDrivers) {
                Map<String, Object> stats = buildDriverPerformanceReport(driver.getId());
                report.append("Driver: ").append(stats.get("driverName"))
                        .append(" (id=").append(stats.get("driverId")).append("): races=")
                        .append(stats.get("races")).append(", wins=").append(stats.get("wins"))
                        .append(", podiums=").append(stats.get("podiums"))
                        .append(", points=").append(stats.get("totalPoints"))
                        .append(", avgFinish=").append(stats.get("averageFinishPosition"))
                        .append(System.lineSeparator());
            }
            String result = report.toString();
            log.info("buildAnalyticsReport[1]: report for team id={} generated ({} chars)",
                    teamId, result.length());
            return result;
        } catch (RuntimeException ex) {
            throw logAndRethrow("buildAnalyticsReport[err]", ex);
        }
    }

    // ---------------------------------------------------------------------
    // Validation helpers
    // ---------------------------------------------------------------------

    private Team requireTeam(long teamId) {
        Team team = teams.get(teamId);
        if (team == null) {
            throw new EntityNotFoundException("Team not found: id=" + teamId);
        }
        return team;
    }

    private TeamMember requireMember(long memberId) {
        TeamMember member = members.get(memberId);
        if (member == null) {
            throw new EntityNotFoundException("Team member not found: id=" + memberId);
        }
        return member;
    }

    private Car requireCar(long carId) {
        Car car = cars.get(carId);
        if (car == null) {
            throw new EntityNotFoundException("Car not found: id=" + carId);
        }
        return car;
    }

    private Race requireRace(long raceId) {
        Race race = races.get(raceId);
        if (race == null) {
            throw new EntityNotFoundException("Race not found: id=" + raceId);
        }
        return race;
    }

    private TireSet requireTireSet(long tireSetId) {
        TireSet tireSet = tireSets.get(tireSetId);
        if (tireSet == null) {
            throw new EntityNotFoundException("Tire set not found: id=" + tireSetId);
        }
        return tireSet;
    }

    private CarSetup requireCarSetup(long setupId) {
        CarSetup setup = carSetups.get(setupId);
        if (setup == null) {
            throw new EntityNotFoundException("Car setup not found: id=" + setupId);
        }
        return setup;
    }

    /**
     * Reverses driver championship statistics when an already recorded race entry is removed.
     *
     * @param entry race entry being deleted
     */
    private void reverseRaceEntryStats(RaceEntry entry) {
        if (entry == null || !entry.isFinished()) {
            return;
        }
        TeamMember member = members.get(entry.getDriverId());
        if (member instanceof Driver driver) {
            driver.setTotalPoints(Math.max(0, driver.getTotalPoints() - entry.getPointsEarned()));
            if (entry.getFinishPosition() == 1 && driver.getWinsCount() > 0) {
                driver.setWinsCount(driver.getWinsCount() - 1);
            }
            persist("reverseRaceEntryStats[db]", () -> database.getTeamMemberProvider().saveRecord(driver));
        }
    }

    private String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Field '" + fieldName + "' must not be blank");
        }
        return value;
    }

    private void validateTeam(Team team) {
        if (team == null) {
            throw new ValidationException("Team must not be null");
        }
        requireText(team.getName(), "name");
        requireText(team.getBaseLocation(), "baseLocation");
        int currentYear = LocalDate.now().getYear();
        if (team.getFoundedYear() < 1900 || team.getFoundedYear() > currentYear + 1) {
            throw new ValidationException("Team founded year is invalid: " + team.getFoundedYear());
        }
        if (team.getSeasonBudgetLimit() < 0) {
            throw new ValidationException("Season budget limit must not be negative");
        }
    }

    private void validateMember(TeamMember member) {
        if (member == null) {
            throw new ValidationException("Team member must not be null");
        }
        requireText(member.getFirstName(), "firstName");
        requireText(member.getLastName(), "lastName");
        requireText(member.getNationality(), "nationality");
        requireText(member.getPhone(), "phone");
        requireText(member.getEmail(), "email");
        if (!member.getEmail().matches(EMAIL_PATTERN)) {
            throw new ValidationException("Invalid email: " + member.getEmail());
        }
        if (member.getBirthDate() == null || member.getHireDate() == null) {
            throw new ValidationException("Birth date and hire date must not be null");
        }
        if (member.getBirthDate().isAfter(LocalDate.now())) {
            throw new ValidationException("Birth date must be in the past");
        }
        if (member.getHireDate().isBefore(member.getBirthDate())) {
            throw new ValidationException("Hire date must not be earlier than birth date");
        }
        if (member.getExperienceYears() < 0) {
            throw new ValidationException("Experience years must not be negative");
        }
        if (member.getSalary() < 0) {
            throw new ValidationException("Salary must not be negative");
        }
        if (member instanceof Driver driver) {
            requireText(driver.getLicenseNumber(), "licenseNumber");
            if (driver.getLicenseExpiryDate() == null) {
                throw new ValidationException("Driver license expiry date must not be null");
            }
            if (driver.getRacingNumber() <= 0) {
                throw new ValidationException("Driver racing number must be positive");
            }
            if (driver.getWeightKg() <= 0) {
                throw new ValidationException("Driver weight must be positive");
            }
            if (driver.getPreferredTireCompound() == null) {
                throw new ValidationException("Driver preferred tire compound must not be null");
            }
        }
        if (member instanceof Mechanic mechanic && mechanic.getAssignedGarageBay() < 0) {
            throw new ValidationException("Assigned garage bay must not be negative");
        }
    }

    private void validateCar(Car car) {
        if (car == null) {
            throw new ValidationException("Car must not be null");
        }
        requireText(car.getChassisNumber(), "chassisNumber");
        requireText(car.getModel(), "model");
        requireText(car.getManufacturer(), "manufacturer");
        if (car.getHorsePower() <= 0) {
            throw new ValidationException("Car horse power must be positive");
        }
        if (car.getWeightKg() <= 0) {
            throw new ValidationException("Car weight must be positive");
        }
        if (car.getMileageKm() < 0) {
            throw new ValidationException("Car mileage must not be negative");
        }
    }

    private void validateCarSetup(CarSetup setup) {
        if (setup == null) {
            throw new ValidationException("Car setup must not be null");
        }
        requireText(setup.getTrackType(), "trackType");
        if (setup.getTireCompound() == null) {
            throw new ValidationException("Setup tire compound must not be null");
        }
        if (setup.getFrontTirePressurePsi() <= 0 || setup.getRearTirePressurePsi() <= 0) {
            throw new ValidationException("Tire pressure must be positive");
        }
        if (setup.getRideHeightMm() <= 0) {
            throw new ValidationException("Ride height must be positive");
        }
    }

    private void validateRace(Race race) {
        if (race == null) {
            throw new ValidationException("Race must not be null");
        }
        requireText(race.getChampionshipName(), "championshipName");
        requireText(race.getName(), "name");
        requireText(race.getCountry(), "country");
        requireText(race.getTrackLocation(), "trackLocation");
        if (race.getRoundNumber() <= 0) {
            throw new ValidationException("Championship round number must be positive");
        }
        if (race.getTrackLengthKm() <= 0) {
            throw new ValidationException("Track length must be positive");
        }
        if (race.getLapsCount() <= 0) {
            throw new ValidationException("Laps count must be positive");
        }
        if (race.getRaceDate() == null) {
            throw new ValidationException("Race date must not be null");
        }
        if (race.getMandatoryPitStops() < 0) {
            throw new ValidationException("Mandatory pit stops count must not be negative");
        }
    }

    private AutosportException logAndRethrow(String marker, RuntimeException ex) {
        log.error("{}: {}", marker, ex.getMessage(), ex);
        if (ex instanceof AutosportException autosportException) {
            return autosportException;
        }
        return new AutosportException("Unexpected error in " + marker, ex);
    }
}
