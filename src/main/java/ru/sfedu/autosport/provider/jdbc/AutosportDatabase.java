package ru.sfedu.autosport.provider.jdbc;

import java.sql.Connection;
import ru.sfedu.autosport.model.finance.FinancialTransaction;
import ru.sfedu.autosport.model.fleet.Car;
import ru.sfedu.autosport.model.fleet.CarSetup;
import ru.sfedu.autosport.model.fleet.MaintenanceRecord;
import ru.sfedu.autosport.model.fleet.TireSet;
import ru.sfedu.autosport.model.fleet.TireUsageRecord;
import ru.sfedu.autosport.model.logistics.LogisticsTransport;
import ru.sfedu.autosport.model.logistics.Supplier;
import ru.sfedu.autosport.model.logistics.SupplyOrder;
import ru.sfedu.autosport.model.racing.Race;
import ru.sfedu.autosport.model.racing.RaceEntry;
import ru.sfedu.autosport.model.team.Team;
import ru.sfedu.autosport.model.team.TeamMember;

/**
 * Facade over the relational H2 database exposing one JDBC CRUD provider per table.
 * Creates all tables/relations on startup and owns the shared JDBC connection.
 */
public class AutosportDatabase implements AutoCloseable {

    private final H2Database database;
    private final TeamJdbcProvider teamProvider;
    private final TeamMemberJdbcProvider teamMemberProvider;
    private final CarJdbcProvider carProvider;
    private final CarSetupJdbcProvider carSetupProvider;
    private final MaintenanceRecordJdbcProvider maintenanceRecordProvider;
    private final TireSetJdbcProvider tireSetProvider;
    private final TireUsageRecordJdbcProvider tireUsageRecordProvider;
    private final RaceJdbcProvider raceProvider;
    private final RaceEntryJdbcProvider raceEntryProvider;
    private final FinancialTransactionJdbcProvider financialTransactionProvider;
    private final SupplierJdbcProvider supplierProvider;
    private final SupplyOrderJdbcProvider supplyOrderProvider;
    private final LogisticsTransportJdbcProvider logisticsTransportProvider;

    /**
     * Opens the default persistent H2 database and creates all providers.
     */
    public AutosportDatabase() {
        this(H2Database.DEFAULT_JDBC_URL, H2Database.DEFAULT_USER, H2Database.DEFAULT_PASSWORD);
    }

    /**
     * Opens an H2 database at the supplied URL and creates all providers.
     *
     * @param jdbcUrl H2 JDBC URL
     */
    public AutosportDatabase(String jdbcUrl) {
        this(jdbcUrl, H2Database.DEFAULT_USER, H2Database.DEFAULT_PASSWORD);
    }

    /**
     * Opens an H2 database with explicit credentials and creates all providers.
     *
     * @param jdbcUrl  H2 JDBC URL
     * @param user     database user
     * @param password database password
     */
    public AutosportDatabase(String jdbcUrl, String user, String password) {
        this.database = new H2Database(jdbcUrl, user, password);
        Connection connection = database.getConnection();
        this.teamProvider = new TeamJdbcProvider(connection);
        this.teamMemberProvider = new TeamMemberJdbcProvider(connection);
        this.carProvider = new CarJdbcProvider(connection);
        this.carSetupProvider = new CarSetupJdbcProvider(connection);
        this.maintenanceRecordProvider = new MaintenanceRecordJdbcProvider(connection);
        this.tireSetProvider = new TireSetJdbcProvider(connection);
        this.tireUsageRecordProvider = new TireUsageRecordJdbcProvider(connection);
        this.raceProvider = new RaceJdbcProvider(connection);
        this.raceEntryProvider = new RaceEntryJdbcProvider(connection);
        this.financialTransactionProvider = new FinancialTransactionJdbcProvider(connection);
        this.supplierProvider = new SupplierJdbcProvider(connection);
        this.supplyOrderProvider = new SupplyOrderJdbcProvider(connection);
        this.logisticsTransportProvider = new LogisticsTransportJdbcProvider(connection);
    }

    /**
     * Returns the underlying H2 database wrapper.
     *
     * @return H2 database
     */
    public H2Database getH2Database() {
        return database;
    }

    public JdbcDataProvider<Team> getTeamProvider() {
        return teamProvider;
    }

    public JdbcDataProvider<TeamMember> getTeamMemberProvider() {
        return teamMemberProvider;
    }

    public JdbcDataProvider<Car> getCarProvider() {
        return carProvider;
    }

    public JdbcDataProvider<CarSetup> getCarSetupProvider() {
        return carSetupProvider;
    }

    public JdbcDataProvider<MaintenanceRecord> getMaintenanceRecordProvider() {
        return maintenanceRecordProvider;
    }

    public JdbcDataProvider<TireSet> getTireSetProvider() {
        return tireSetProvider;
    }

    public JdbcDataProvider<TireUsageRecord> getTireUsageRecordProvider() {
        return tireUsageRecordProvider;
    }

    public JdbcDataProvider<Race> getRaceProvider() {
        return raceProvider;
    }

    public JdbcDataProvider<RaceEntry> getRaceEntryProvider() {
        return raceEntryProvider;
    }

    public JdbcDataProvider<FinancialTransaction> getFinancialTransactionProvider() {
        return financialTransactionProvider;
    }

    public JdbcDataProvider<Supplier> getSupplierProvider() {
        return supplierProvider;
    }

    public JdbcDataProvider<SupplyOrder> getSupplyOrderProvider() {
        return supplyOrderProvider;
    }

    public JdbcDataProvider<LogisticsTransport> getLogisticsTransportProvider() {
        return logisticsTransportProvider;
    }

    @Override
    public void close() {
        database.close();
    }
}
