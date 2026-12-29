package ru.sfedu.autosport.provider.jdbc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.exception.DatabaseIntegrityException;

/**
 * Manages a single H2 JDBC connection and the full relational schema.
 * Tables are created with primary keys, sequences, foreign keys and indexes.
 * The default URL uses the file database {@code data/h2db.mv.db}; an explicit URL
 * can be supplied from configuration ({@code db.url}).
 */
public class H2Database implements AutoCloseable {

    private static final Logger log = LogManager.getLogger(H2Database.class);

    /** Default persistent H2 file database URL. */
    public static final String DEFAULT_JDBC_URL = "jdbc:h2:file:./data/h2db;DB_CLOSE_DELAY=-1";
    public static final String DEFAULT_USER = "sa";
    public static final String DEFAULT_PASSWORD = "";

    private final String jdbcUrl;
    private final Connection connection;

    /**
     * Opens the default persistent H2 database and initializes the schema.
     */
    public H2Database() {
        this(DEFAULT_JDBC_URL, DEFAULT_USER, DEFAULT_PASSWORD);
    }

    /**
     * Opens the H2 database at the supplied URL and initializes the schema.
     *
     * @param jdbcUrl H2 JDBC URL
     */
    public H2Database(String jdbcUrl) {
        this(jdbcUrl, DEFAULT_USER, DEFAULT_PASSWORD);
    }

    /**
     * Opens the H2 database with explicit credentials and initializes the schema.
     *
     * @param jdbcUrl  H2 JDBC URL
     * @param user     database user
     * @param password database password
     */
    public H2Database(String jdbcUrl, String user, String password) {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            throw new DatabaseIntegrityException("H2 JDBC URL must not be blank");
        }
        this.jdbcUrl = jdbcUrl.trim();
        ensureParentDirectory(this.jdbcUrl);
        try {
            log.info("H2Database[0]: opening connection to {}", this.jdbcUrl);
            connection = DriverManager.getConnection(this.jdbcUrl,
                    user == null ? DEFAULT_USER : user,
                    password == null ? DEFAULT_PASSWORD : password);
            connection.setAutoCommit(true);
            initSchema();
            log.info("H2Database[1]: schema initialized successfully");
        } catch (SQLException ex) {
            throw new DatabaseIntegrityException("Failed to open H2 database: " + ex.getMessage(), ex);
        }
    }

    /**
     * Returns the JDBC URL of this database.
     *
     * @return JDBC URL
     */
    public String getJdbcUrl() {
        return jdbcUrl;
    }

    /**
     * Returns the shared H2 connection.
     *
     * @return JDBC connection
     */
    public Connection getConnection() {
        return connection;
    }

    /**
     * Closes the H2 connection.
     */
    @Override
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                log.info("H2Database: connection closed");
            }
        } catch (SQLException ex) {
            log.warn("H2Database[err]: failed to close connection: {}", ex.getMessage());
        }
    }

    private void ensureParentDirectory(String url) {
        if (!url.startsWith("jdbc:h2:file:")) {
            return;
        }
        String pathPart = url.substring("jdbc:h2:file:".length());
        int semicolon = pathPart.indexOf(';');
        if (semicolon >= 0) {
            pathPart = pathPart.substring(0, semicolon);
        }
        try {
            Path dbPath = Path.of(pathPart).toAbsolutePath().normalize();
            Path parent = dbPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException | RuntimeException ex) {
            log.warn("H2Database[err]: failed to create directory for {}: {}", url, ex.getMessage());
        }
    }

    private void initSchema() throws SQLException {
        try (Statement st = connection.createStatement()) {
            // ================================================================
            // Sequences: <TABLE_NAME>_SEQ, generated IDs for CRUD providers
            // ================================================================
            execute(st, "CREATE SEQUENCE IF NOT EXISTS TEAMS_SEQ START WITH 1");
            execute(st, "CREATE SEQUENCE IF NOT EXISTS TEAM_MEMBERS_SEQ START WITH 1");
            execute(st, "CREATE SEQUENCE IF NOT EXISTS CARS_SEQ START WITH 1");
            execute(st, "CREATE SEQUENCE IF NOT EXISTS CAR_SETUPS_SEQ START WITH 1");
            execute(st, "CREATE SEQUENCE IF NOT EXISTS MAINTENANCE_RECORDS_SEQ START WITH 1");
            execute(st, "CREATE SEQUENCE IF NOT EXISTS TIRE_SETS_SEQ START WITH 1");
            execute(st, "CREATE SEQUENCE IF NOT EXISTS TIRE_USAGE_RECORDS_SEQ START WITH 1");
            execute(st, "CREATE SEQUENCE IF NOT EXISTS RACES_SEQ START WITH 1");
            execute(st, "CREATE SEQUENCE IF NOT EXISTS RACE_ENTRIES_SEQ START WITH 1");
            execute(st, "CREATE SEQUENCE IF NOT EXISTS FINANCIAL_TRANSACTIONS_SEQ START WITH 1");
            execute(st, "CREATE SEQUENCE IF NOT EXISTS SUPPLIERS_SEQ START WITH 1");
            execute(st, "CREATE SEQUENCE IF NOT EXISTS SUPPLY_ORDERS_SEQ START WITH 1");
            execute(st, "CREATE SEQUENCE IF NOT EXISTS LOGISTICS_TRANSPORTS_SEQ START WITH 1");

            // ================================================================
            // Teams
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS teams (
                    id BIGINT PRIMARY KEY,
                    name VARCHAR(255) NOT NULL,
                    base_location VARCHAR(255),
                    founded_year INT,
                    championship_category VARCHAR(100),
                    base_currency VARCHAR(10),
                    season_budget_limit DOUBLE,
                    current_balance DOUBLE
                )
                """);
            execute(st, "CREATE INDEX IF NOT EXISTS idx_teams_name ON teams(name)");

            // ================================================================
            // Team members (single-table inheritance, member_type discriminator)
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS team_members (
                    id BIGINT PRIMARY KEY,
                    team_id BIGINT NOT NULL,
                    member_type VARCHAR(50) NOT NULL,
                    first_name VARCHAR(100),
                    last_name VARCHAR(100),
                    middle_name VARCHAR(100),
                    birth_date DATE,
                    nationality VARCHAR(10),
                    phone VARCHAR(50),
                    email VARCHAR(255),
                    hire_date DATE,
                    experience_years INT,
                    salary DOUBLE,
                    is_active BOOLEAN,
                    department VARCHAR(100),
                    position_title VARCHAR(100),
                    access_level VARCHAR(50),
                    training_focus VARCHAR(255),
                    coaching_license VARCHAR(100),
                    license_number VARCHAR(100),
                    license_expiry_date DATE,
                    racing_number INT,
                    weight_kg DOUBLE,
                    preferred_tire_compound VARCHAR(20),
                    total_points INT,
                    wins_count INT,
                    medical_cleared BOOLEAN,
                    specialization VARCHAR(255),
                    certification_level VARCHAR(100),
                    is_tire_specialist BOOLEAN,
                    pit_stop_role VARCHAR(100),
                    assigned_garage_bay INT,
                    tool_certification VARCHAR(255),
                    medical_specialty VARCHAR(255),
                    medical_license_id VARCHAR(100),
                    emergency_certified BOOLEAN,
                    CONSTRAINT fk_team_members_team FOREIGN KEY (team_id)
                        REFERENCES teams(id) ON DELETE CASCADE
                )
                """);
            execute(st, "CREATE INDEX IF NOT EXISTS idx_team_members_team ON team_members(team_id)");
            execute(st, "CREATE INDEX IF NOT EXISTS idx_team_members_email ON team_members(email)");

            // ================================================================
            // Cars
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS cars (
                    id BIGINT PRIMARY KEY,
                    chassis_number VARCHAR(100) NOT NULL,
                    model VARCHAR(255),
                    manufacturer VARCHAR(255),
                    engine_model VARCHAR(255),
                    horse_power INT,
                    weight_kg DOUBLE,
                    mileage_km DOUBLE,
                    role VARCHAR(50),
                    status VARCHAR(50),
                    team_id BIGINT,
                    CONSTRAINT fk_cars_team FOREIGN KEY (team_id)
                        REFERENCES teams(id) ON DELETE SET NULL
                )
                """);
            execute(st, "CREATE UNIQUE INDEX IF NOT EXISTS uq_cars_chassis_number ON cars(chassis_number)");
            execute(st, "CREATE INDEX IF NOT EXISTS idx_cars_team ON cars(team_id)");

            // ================================================================
            // Car setups
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS car_setups (
                    id BIGINT PRIMARY KEY,
                    version_tag VARCHAR(255),
                    track_type VARCHAR(255),
                    tire_compound VARCHAR(50),
                    front_tire_pressure_psi DOUBLE,
                    rear_tire_pressure_psi DOUBLE,
                    front_camber_deg DOUBLE,
                    rear_camber_deg DOUBLE,
                    front_wing_angle DOUBLE,
                    rear_wing_angle DOUBLE,
                    ride_height_mm DOUBLE,
                    created_at TIMESTAMP,
                    car_id BIGINT NOT NULL,
                    engineer_id BIGINT,
                    CONSTRAINT fk_car_setups_car FOREIGN KEY (car_id)
                        REFERENCES cars(id) ON DELETE CASCADE,
                    CONSTRAINT fk_car_setups_engineer FOREIGN KEY (engineer_id)
                        REFERENCES team_members(id) ON DELETE SET NULL
                )
                """);
            execute(st, "CREATE INDEX IF NOT EXISTS idx_car_setups_car ON car_setups(car_id)");

            // ================================================================
            // Maintenance records
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS maintenance_records (
                    id BIGINT PRIMARY KEY,
                    car_id BIGINT NOT NULL,
                    maintenance_type VARCHAR(255),
                    scheduled_date DATE,
                    completed_date DATE,
                    work_description VARCHAR(1000),
                    wheel_alignment_checked BOOLEAN,
                    labor_hours DOUBLE,
                    status VARCHAR(50),
                    mechanic_id BIGINT,
                    CONSTRAINT fk_maintenance_car FOREIGN KEY (car_id)
                        REFERENCES cars(id) ON DELETE CASCADE,
                    CONSTRAINT fk_maintenance_mechanic FOREIGN KEY (mechanic_id)
                        REFERENCES team_members(id) ON DELETE SET NULL
                )
                """);
            execute(st, "CREATE INDEX IF NOT EXISTS idx_maintenance_car ON maintenance_records(car_id)");

            // ================================================================
            // Suppliers
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS suppliers (
                    id BIGINT PRIMARY KEY,
                    company_name VARCHAR(255) NOT NULL,
                    supply_category VARCHAR(100),
                    contact_person VARCHAR(255),
                    phone VARCHAR(50),
                    email VARCHAR(255),
                    country VARCHAR(100),
                    contract_number VARCHAR(100)
                )
                """);
            execute(st, "CREATE INDEX IF NOT EXISTS idx_suppliers_company_name ON suppliers(company_name)");

            // ================================================================
            // Supply orders
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS supply_orders (
                    id BIGINT PRIMARY KEY,
                    order_number VARCHAR(100) NOT NULL,
                    category VARCHAR(100),
                    order_date DATE,
                    expected_delivery_date DATE,
                    actual_delivery_date DATE,
                    item_description VARCHAR(1000),
                    quantity INT,
                    unit_price DOUBLE,
                    status VARCHAR(50),
                    team_id BIGINT NOT NULL,
                    supplier_id BIGINT NOT NULL,
                    CONSTRAINT fk_supply_orders_team FOREIGN KEY (team_id)
                        REFERENCES teams(id) ON DELETE CASCADE,
                    CONSTRAINT fk_supply_orders_supplier FOREIGN KEY (supplier_id)
                        REFERENCES suppliers(id) ON DELETE CASCADE
                )
                """);
            execute(st, "CREATE UNIQUE INDEX IF NOT EXISTS uq_supply_orders_order_number ON supply_orders(order_number)");
            execute(st, "CREATE INDEX IF NOT EXISTS idx_supply_orders_team ON supply_orders(team_id)");

            // ================================================================
            // Financial transactions
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS financial_transactions (
                    id BIGINT PRIMARY KEY,
                    team_id BIGINT NOT NULL,
                    transaction_date DATE,
                    type VARCHAR(50),
                    category VARCHAR(50),
                    amount DOUBLE,
                    currency VARCHAR(10),
                    invoice_number VARCHAR(100),
                    description VARCHAR(1000),
                    supply_order_id BIGINT,
                    CONSTRAINT fk_financial_transactions_team FOREIGN KEY (team_id)
                        REFERENCES teams(id) ON DELETE CASCADE,
                    CONSTRAINT fk_financial_transactions_supply_order FOREIGN KEY (supply_order_id)
                        REFERENCES supply_orders(id) ON DELETE SET NULL
                )
                """);
            execute(st, "CREATE INDEX IF NOT EXISTS idx_financial_transactions_team ON financial_transactions(team_id)");

            // ================================================================
            // Races
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS races (
                    id BIGINT PRIMARY KEY,
                    championship_name VARCHAR(255),
                    round_number INT,
                    name VARCHAR(255),
                    country VARCHAR(100),
                    track_location VARCHAR(255),
                    track_length_km DOUBLE,
                    laps_count INT,
                    race_date DATE,
                    track_temp_c DOUBLE,
                    mandatory_pit_stops INT
                )
                """);
            execute(st, "CREATE INDEX IF NOT EXISTS idx_races_name ON races(name)");

            // ================================================================
            // Race entries
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS race_entries (
                    id BIGINT PRIMARY KEY,
                    race_id BIGINT NOT NULL,
                    driver_id BIGINT NOT NULL,
                    car_id BIGINT NOT NULL,
                    registration_date TIMESTAMP,
                    grid_position INT,
                    finish_position INT,
                    best_lap_time VARCHAR(50),
                    pit_stops_count INT,
                    points_earned INT,
                    is_finished BOOLEAN,
                    dnf_reason VARCHAR(255),
                    CONSTRAINT fk_race_entries_race FOREIGN KEY (race_id)
                        REFERENCES races(id) ON DELETE CASCADE,
                    CONSTRAINT fk_race_entries_driver FOREIGN KEY (driver_id)
                        REFERENCES team_members(id) ON DELETE CASCADE,
                    CONSTRAINT fk_race_entries_car FOREIGN KEY (car_id)
                        REFERENCES cars(id) ON DELETE CASCADE
                )
                """);
            execute(st, "CREATE INDEX IF NOT EXISTS idx_race_entries_race ON race_entries(race_id)");

            // ================================================================
            // Tire sets (depends on cars and supply_orders)
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS tire_sets (
                    id BIGINT PRIMARY KEY,
                    set_code VARCHAR(100) NOT NULL,
                    compound VARCHAR(50),
                    received_date DATE,
                    wear_percent DOUBLE,
                    tread_depth_mm DOUBLE,
                    heat_cycles_count INT,
                    total_mileage_km DOUBLE,
                    status VARCHAR(50),
                    car_id BIGINT,
                    supply_order_id BIGINT,
                    maintenance_record_ids VARCHAR(1000),
                    CONSTRAINT fk_tire_sets_car FOREIGN KEY (car_id)
                        REFERENCES cars(id) ON DELETE SET NULL,
                    CONSTRAINT fk_tire_sets_supply_order FOREIGN KEY (supply_order_id)
                        REFERENCES supply_orders(id) ON DELETE SET NULL
                )
                """);
            execute(st, "ALTER TABLE tire_sets ADD COLUMN IF NOT EXISTS maintenance_record_ids VARCHAR(1000)");
            execute(st, "CREATE UNIQUE INDEX IF NOT EXISTS uq_tire_sets_set_code ON tire_sets(set_code)");
            execute(st, "CREATE INDEX IF NOT EXISTS idx_tire_sets_car ON tire_sets(car_id)");

            // ================================================================
            // Tire usage records (depends on tire_sets and race_entries)
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS tire_usage_records (
                    id BIGINT PRIMARY KEY,
                    tire_set_id BIGINT NOT NULL,
                    race_entry_id BIGINT,
                    session_type VARCHAR(50),
                    usage_date DATE,
                    stint_order INT,
                    laps_completed INT,
                    distance_km DOUBLE,
                    wear_before_percent DOUBLE,
                    wear_after_percent DOUBLE,
                    heat_cycles_added INT,
                    avg_track_temp_c DOUBLE,
                    CONSTRAINT fk_tire_usage_tire_set FOREIGN KEY (tire_set_id)
                        REFERENCES tire_sets(id) ON DELETE CASCADE,
                    CONSTRAINT fk_tire_usage_race_entry FOREIGN KEY (race_entry_id)
                        REFERENCES race_entries(id) ON DELETE SET NULL
                )
                """);
            execute(st, "CREATE INDEX IF NOT EXISTS idx_tire_usage_tire_set ON tire_usage_records(tire_set_id)");

            // ================================================================
            // Logistics transports (depends on teams and races)
            // ================================================================
            execute(st, """
                CREATE TABLE IF NOT EXISTS logistics_transports (
                    id BIGINT PRIMARY KEY,
                    transport_type VARCHAR(50),
                    departure_location VARCHAR(255),
                    destination_location VARCHAR(255),
                    departure_date DATE,
                    arrival_date DATE,
                    cargo_description VARCHAR(1000),
                    passengers_count INT,
                    status VARCHAR(50),
                    team_id BIGINT NOT NULL,
                    race_id BIGINT,
                    CONSTRAINT fk_logistics_transports_team FOREIGN KEY (team_id)
                        REFERENCES teams(id) ON DELETE CASCADE,
                    CONSTRAINT fk_logistics_transports_race FOREIGN KEY (race_id)
                        REFERENCES races(id) ON DELETE SET NULL
                )
                """);
            execute(st, "CREATE INDEX IF NOT EXISTS idx_logistics_transports_team ON logistics_transports(team_id)");

            log.debug("H2Database: all tables, sequences and indexes created");
        }
    }

    private void execute(Statement st, String sql) throws SQLException {
        st.execute(sql);
    }
}
