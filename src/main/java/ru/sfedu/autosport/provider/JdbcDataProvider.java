package ru.sfedu.autosport.provider;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.exception.DataProviderException;
import ru.sfedu.autosport.exception.EntityNotFoundException;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.utils.JsonUtils;

/**
 * JDBC implementation of {@link IDataProvider} supporting platform switching through
 * {@link DatabaseConfig} ({@code db.platform=h2|mysql}).
 * Each entity class is stored in its own table {@code autosport_<entity>} with columns
 * {@code id BIGINT PRIMARY KEY} and {@code payload <text> NOT NULL}; the payload is the
 * JSON representation of the entity.
 *
 * @param <T> domain entity type managed by the provider
 */
public class JdbcDataProvider<T> implements IDataProvider<T> {

    private static final Logger log = LogManager.getLogger(JdbcDataProvider.class);

    private final Class<T> entityClass;
    private final DatabaseConfig config;
    private final String tableName;
    private final Method idGetter;
    private final Method idSetter;
    private volatile boolean initialized;

    /**
     * Creates a JDBC data provider for the given entity class and database settings.
     *
     * @param entityClass entity class with {@code Long getId()} and public no-arg constructor
     * @param config      database connection settings
     */
    public JdbcDataProvider(Class<T> entityClass, DatabaseConfig config) {
        if (entityClass == null) {
            throw new ValidationException("Entity class must not be null");
        }
        if (config == null) {
            throw new ValidationException("Database config must not be null");
        }
        this.entityClass = entityClass;
        this.config = config;
        this.tableName = config.tableName(entityClass);
        this.idGetter = resolveIdGetter(entityClass);
        this.idSetter = resolveIdSetter(entityClass);
        validateEntity(entityClass);
        log.debug("JdbcDataProvider[0]: {} provider for {} uses table {} on {}",
                config.getPlatform().getCode(), entityClass.getSimpleName(), tableName, config.getUrl());
    }

    @Override
    public synchronized void initDataSource() {
        log.debug("initDataSource[0]: creating table {} for {}", tableName, entityClass.getSimpleName());
        try {
            Class.forName(config.getPlatform().getDriverClassName());
        } catch (ClassNotFoundException ex) {
            log.error("initDataSource[err]: JDBC driver not found for {}: {}",
                    config.getPlatform(), ex.getMessage(), ex);
            throw new DataProviderException("JDBC driver not found for " + config.getPlatform()
                    + ": " + config.getPlatform().getDriverClassName(), ex);
        }
        String ddl = "CREATE TABLE IF NOT EXISTS " + tableName
                + " (id BIGINT PRIMARY KEY, payload " + config.getPlatform().getPayloadColumnType()
                + " NOT NULL)";
        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(ddl);
            initialized = true;
            log.info("initDataSource[1]: initialized table {} on {}", tableName, config.getPlatform().getCode());
        } catch (SQLException ex) {
            log.error("initDataSource[err]: failed to initialize table {}: {}", tableName, ex.getMessage(), ex);
            throw new DataProviderException("Failed to initialize table " + tableName + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public synchronized T saveRecord(T record) {
        log.debug("saveRecord[0]: saving {} record to {}", entityClass.getSimpleName(), tableName);
        validateRecord(record);
        String payload = JsonUtils.objectToJson(record);
        try {
            ensureInitialized();
            try (Connection connection = openConnection()) {
                Long id = getRecordId(record);
                if (id == null) {
                    id = nextId(connection);
                    setRecordId(record, id);
                    payload = JsonUtils.objectToJson(record);
                    insert(connection, id, payload);
                    log.debug("saveRecord[1]: generated id={} for {}", id, entityClass.getSimpleName());
                } else if (exists(connection, id)) {
                    update(connection, id, payload);
                    log.debug("saveRecord[1]: replaced {} record id={}", entityClass.getSimpleName(), id);
                } else {
                    insert(connection, id, payload);
                    log.debug("saveRecord[1]: appended {} record id={}", entityClass.getSimpleName(), id);
                }
                log.info("saveRecord[2]: {} record id={} saved to {}", entityClass.getSimpleName(), id, tableName);
                return record;
            }
        } catch (ValidationException | DataProviderException ex) {
            throw ex;
        } catch (SQLException ex) {
            log.error("saveRecord[err]: failed to save {} record: {}", entityClass.getSimpleName(), ex.getMessage(), ex);
            throw new DataProviderException("Failed to save " + entityClass.getSimpleName()
                    + " record to table " + tableName + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public synchronized T updateRecord(T record) {
        log.debug("updateRecord[0]: updating {} record in {}", entityClass.getSimpleName(), tableName);
        validateRecord(record);
        Long id = getRecordId(record);
        if (id == null) {
            throw new ValidationException("Record id must not be null for update in "
                    + entityClass.getSimpleName());
        }
        String payload = JsonUtils.objectToJson(record);
        try {
            ensureInitialized();
            try (Connection connection = openConnection()) {
                int updated = update(connection, id, payload);
                if (updated == 0) {
                    throw new EntityNotFoundException(entityClass.getSimpleName() + " record with id=" + id
                            + " was not found in table " + tableName);
                }
                log.info("updateRecord[1]: {} record id={} updated in {}", entityClass.getSimpleName(), id, tableName);
                return record;
            }
        } catch (ValidationException | EntityNotFoundException | DataProviderException ex) {
            throw ex;
        } catch (SQLException ex) {
            log.error("updateRecord[err]: failed to update {} record id={}: {}",
                    entityClass.getSimpleName(), id, ex.getMessage(), ex);
            throw new DataProviderException("Failed to update " + entityClass.getSimpleName()
                    + " record id=" + id + " in table " + tableName + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public synchronized boolean deleteRecord(T record) {
        log.debug("deleteRecord[0]: deleting record from {}", tableName);
        validateRecord(record);
        Long id = getRecordId(record);
        if (id == null) {
            throw new ValidationException("Record id must not be null for delete in "
                    + entityClass.getSimpleName());
        }
        return deleteRecord(id.longValue());
    }

    @Override
    public synchronized boolean deleteRecord(long id) {
        log.debug("deleteRecord[1]: deleting {} record id={} from {}", entityClass.getSimpleName(), id, tableName);
        try {
            ensureInitialized();
            try (Connection connection = openConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "DELETE FROM " + tableName + " WHERE id = ?")) {
                statement.setLong(1, id);
                int deleted = statement.executeUpdate();
                log.info("deleteRecord[2]: {} record id={} deleted={}",
                        entityClass.getSimpleName(), id, deleted > 0);
                return deleted > 0;
            }
        } catch (DataProviderException ex) {
            throw ex;
        } catch (SQLException ex) {
            log.error("deleteRecord[err]: failed to delete {} record id={}: {}",
                    entityClass.getSimpleName(), id, ex.getMessage(), ex);
            throw new DataProviderException("Failed to delete " + entityClass.getSimpleName()
                    + " record id=" + id + " from table " + tableName + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public synchronized Optional<T> getRecordById(long id) {
        log.debug("getRecordById[0]: looking up {} record id={} in {}", entityClass.getSimpleName(), id, tableName);
        try {
            ensureInitialized();
            try (Connection connection = openConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT payload FROM " + tableName + " WHERE id = ?")) {
                statement.setLong(1, id);
                try (ResultSet resultSet = statement.executeQuery()) {
                    Optional<T> result = resultSet.next()
                            ? Optional.of(JsonUtils.jsonToObject(resultSet.getString(1), entityClass))
                            : Optional.empty();
                    log.debug("getRecordById[1]: {} record id={} found={}",
                            entityClass.getSimpleName(), id, result.isPresent());
                    return result;
                }
            }
        } catch (DataProviderException ex) {
            throw ex;
        } catch (SQLException ex) {
            log.error("getRecordById[err]: failed to read {} record id={}: {}",
                    entityClass.getSimpleName(), id, ex.getMessage(), ex);
            throw new DataProviderException("Failed to find " + entityClass.getSimpleName()
                    + " record id=" + id + " in table " + tableName + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public synchronized List<T> getAllRecords() {
        log.debug("getAllRecords[0]: loading all {} records from {}", entityClass.getSimpleName(), tableName);
        try {
            ensureInitialized();
            try (Connection connection = openConnection();
                 PreparedStatement statement = connection.prepareStatement(
                         "SELECT payload FROM " + tableName + " ORDER BY id");
                 ResultSet resultSet = statement.executeQuery()) {
                List<T> records = new ArrayList<>();
                while (resultSet.next()) {
                    records.add(JsonUtils.jsonToObject(resultSet.getString(1), entityClass));
                }
                log.debug("getAllRecords[1]: loaded {} {} records",
                        records.size(), entityClass.getSimpleName());
                return List.copyOf(records);
            }
        } catch (DataProviderException ex) {
            throw ex;
        } catch (SQLException ex) {
            log.error("getAllRecords[err]: failed to read {} records: {}",
                    entityClass.getSimpleName(), ex.getMessage(), ex);
            throw new DataProviderException("Failed to read " + entityClass.getSimpleName()
                    + " records from table " + tableName + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public synchronized void deleteAll() {
        log.debug("deleteAll[0]: deleting all {} records from {}", entityClass.getSimpleName(), tableName);
        try {
            ensureInitialized();
            try (Connection connection = openConnection();
                 Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM " + tableName);
                log.info("deleteAll[1]: all {} records deleted from {}", entityClass.getSimpleName(), tableName);
            }
        } catch (DataProviderException ex) {
            throw ex;
        } catch (SQLException ex) {
            log.error("deleteAll[err]: failed to delete all {} records: {}",
                    entityClass.getSimpleName(), ex.getMessage(), ex);
            throw new DataProviderException("Failed to delete all " + entityClass.getSimpleName()
                    + " records from table " + tableName + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public Path getDataSourcePath() {
        return Path.of(tableName + ".jdbc");
    }

    @Override
    public String getDataSourceDescription() {
        return config.getPlatform().getCode() + ":" + config.getUrl() + "/" + tableName;
    }

    @Override
    public Class<T> getEntityClass() {
        return entityClass;
    }

    /**
     * Returns the database settings used by this provider.
     *
     * @return database configuration
     */
    public DatabaseConfig getDatabaseConfig() {
        return config;
    }

    /**
     * Returns the database table name used for the entity class.
     *
     * @return table name
     */
    public String getTableName() {
        return tableName;
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(config.getUrl(), config.getUser(), config.getPassword());
    }

    private void ensureInitialized() {
        if (!initialized) {
            initDataSource();
        }
    }

    private boolean exists(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM " + tableName + " WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private void insert(Connection connection, long id, String payload) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO " + tableName + " (id, payload) VALUES (?, ?)")) {
            statement.setLong(1, id);
            statement.setString(2, payload);
            statement.executeUpdate();
        }
    }

    private int update(Connection connection, long id, String payload) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE " + tableName + " SET payload = ? WHERE id = ?")) {
            statement.setString(1, payload);
            statement.setLong(2, id);
            return statement.executeUpdate();
        }
    }

    private long nextId(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "SELECT COALESCE(MAX(id), 0) + 1 FROM " + tableName)) {
            resultSet.next();
            return resultSet.getLong(1);
        }
    }

    private void validateRecord(T record) {
        if (record == null) {
            throw new ValidationException("Record must not be null for " + entityClass.getSimpleName());
        }
    }

    private Long getRecordId(T record) {
        try {
            Object id = idGetter.invoke(record);
            return id == null ? null : ((Number) id).longValue();
        } catch (IllegalAccessException | InvocationTargetException | ClassCastException ex) {
            throw new DataProviderException("Failed to read id of " + entityClass.getSimpleName()
                    + ": " + ex.getMessage(), ex);
        }
    }

    private void setRecordId(T record, long id) {
        try {
            idSetter.invoke(record, id);
        } catch (IllegalAccessException | InvocationTargetException ex) {
            throw new DataProviderException("Failed to set id of " + entityClass.getSimpleName()
                    + ": " + ex.getMessage(), ex);
        }
    }

    private static void validateEntity(Class<?> entityClass) {
        try {
            Object sample = entityClass.getDeclaredConstructor().newInstance();
            Objects.requireNonNull(sample);
        } catch (ReflectiveOperationException ex) {
            throw new ValidationException("Entity " + entityClass.getSimpleName()
                    + " must have a public no-argument constructor", ex);
        }
    }

    private static Method resolveIdGetter(Class<?> entityClass) {
        try {
            Method getter = entityClass.getMethod("getId");
            if (!Long.class.equals(getter.getReturnType()) && !long.class.equals(getter.getReturnType())) {
                throw new ValidationException("Entity " + entityClass.getSimpleName()
                        + " getId() must return Long");
            }
            return getter;
        } catch (NoSuchMethodException ex) {
            throw new ValidationException("Entity " + entityClass.getSimpleName()
                    + " must declare public Long getId()", ex);
        }
    }

    private static Method resolveIdSetter(Class<?> entityClass) {
        try {
            return entityClass.getMethod("setId", Long.class);
        } catch (NoSuchMethodException ex) {
            throw new ValidationException("Entity " + entityClass.getSimpleName()
                    + " must declare public void setId(Long)", ex);
        }
    }
}
