package ru.sfedu.autosport.provider.jdbc;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.sql.Connection;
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
import ru.sfedu.autosport.exception.DatabaseIntegrityException;
import ru.sfedu.autosport.exception.EntityNotFoundException;
import ru.sfedu.autosport.exception.ValidationException;

/**
 * Base implementation of a JDBC-backed {@link JdbcDataProvider}.
 * A concrete provider only supplies table-specific DDL, insert/update/select SQL
 * and row mapping; this class manages the connection, transactions and common CRUD.
 * Each provider works with its own table; {@code id} is the primary key.
 *
 * @param <T> domain entity type managed by the provider
 */
public abstract class AbstractJdbcDataProvider<T> implements JdbcDataProvider<T> {

    private final Logger log = LogManager.getLogger(getClass());

    private final Class<T> entityClass;
    private final String tableName;
    private final Connection connection;
    private final Method idGetter;
    private final Method idSetter;

    /**
     * Creates a JDBC data provider for the given entity class and table.
     *
     * @param entityClass entity class with a public no-argument constructor,
     *                    {@code Long getId()} and {@code void setId(Long)}
     * @param tableName   database table name
     * @param connection  shared H2 connection
     */
    protected AbstractJdbcDataProvider(Class<T> entityClass, String tableName, Connection connection) {
        if (entityClass == null) {
            throw new ValidationException("Entity class must not be null");
        }
        if (tableName == null || tableName.isBlank()) {
            throw new ValidationException("Table name must not be blank");
        }
        if (connection == null) {
            throw new ValidationException("Connection must not be null");
        }
        this.entityClass = entityClass;
        this.tableName = tableName;
        this.connection = connection;
        this.idGetter = resolveIdGetter(entityClass);
        this.idSetter = resolveIdSetter(entityClass);
        log.debug("AbstractJdbcDataProvider[0]: {} -> table '{}'", entityClass.getSimpleName(), tableName);
    }

    /**
     * Returns the H2 connection used by this provider.
     *
     * @return JDBC connection
     */
    protected Connection getConnection() {
        return connection;
    }

    /**
     * Returns the table name managed by this provider.
     *
     * @return table name
     */
    @Override
    public final String getTableName() {
        return tableName;
    }

    /**
     * Returns the domain entity class managed by this provider.
     *
     * @return entity class
     */
    @Override
    public final Class<T> getEntityClass() {
        return entityClass;
    }

    @Override
    public final T saveRecord(T record) {
        log.debug("saveRecord[0]: saving {} to table '{}'", entityClass.getSimpleName(), tableName);
        validateRecord(record);
        try {
            Long id = getRecordId(record);
            if (id == null || id == 0L) {
                id = nextId();
                setRecordId(record, id);
                insertRecord(record);
                log.info("saveRecord[1]: inserted {} id={} into '{}'", entityClass.getSimpleName(), id, tableName);
            } else if (exists(id)) {
                updateRecordInternal(record);
                log.info("saveRecord[1]: replaced {} id={} in '{}'", entityClass.getSimpleName(), id, tableName);
            } else {
                insertRecord(record);
                log.info("saveRecord[1]: inserted {} with explicit id={} into '{}'",
                        entityClass.getSimpleName(), id, tableName);
            }
            return record;
        } catch (ValidationException | EntityNotFoundException | DatabaseIntegrityException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new DatabaseIntegrityException("Failed to save " + entityClass.getSimpleName()
                    + " to table '" + tableName + "': " + ex.getMessage(), ex);
        }
    }

    @Override
    public final T updateRecord(T record) {
        log.debug("updateRecord[0]: updating {} in table '{}'", entityClass.getSimpleName(), tableName);
        validateRecord(record);
        Long id = getRecordId(record);
        if (id == null || id == 0L) {
            throw new ValidationException("Record id must not be null for update in " + entityClass.getSimpleName());
        }
        try {
            if (!exists(id)) {
                throw new EntityNotFoundException(entityClass.getSimpleName() + " with id=" + id
                        + " was not found in table '" + tableName + "'");
            }
            updateRecordInternal(record);
            log.info("updateRecord[1]: {} id={} updated in '{}'", entityClass.getSimpleName(), id, tableName);
            return record;
        } catch (ValidationException | EntityNotFoundException | DatabaseIntegrityException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new DatabaseIntegrityException("Failed to update " + entityClass.getSimpleName()
                    + " id=" + id + " in table '" + tableName + "': " + ex.getMessage(), ex);
        }
    }

    @Override
    public final boolean deleteRecord(T record) {
        log.debug("deleteRecord[0]: deleting record from table '{}'", tableName);
        validateRecord(record);
        Long id = getRecordId(record);
        if (id == null || id == 0L) {
            throw new ValidationException("Record id must not be null for delete in " + entityClass.getSimpleName());
        }
        return deleteRecord(id.longValue());
    }

    @Override
    public final boolean deleteRecord(long id) {
        log.debug("deleteRecord[1]: deleting {} id={} from table '{}'", entityClass.getSimpleName(), id, tableName);
        try {
            if (!exists(id)) {
                log.info("deleteRecord[2]: {} id={} was not found in '{}'", entityClass.getSimpleName(), id, tableName);
                return false;
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "DELETE FROM " + tableName + " WHERE id = ?")) {
                ps.setLong(1, id);
                int rows = ps.executeUpdate();
                log.info("deleteRecord[2]: {} id={} deleted from '{}' (rows={})",
                        entityClass.getSimpleName(), id, tableName, rows);
                return rows > 0;
            }
        } catch (DatabaseIntegrityException | EntityNotFoundException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new DatabaseIntegrityException("Failed to delete " + entityClass.getSimpleName()
                    + " id=" + id + " from table '" + tableName + "': " + ex.getMessage(), ex);
        }
    }

    @Override
    public final Optional<T> getRecordById(long id) {
        log.debug("getRecordById[0]: looking up {} id={} in table '{}'", entityClass.getSimpleName(), id, tableName);
        try {
            Optional<T> result = findById(id);
            log.debug("getRecordById[1]: {} id={} found={}", entityClass.getSimpleName(), id, result.isPresent());
            return result;
        } catch (DatabaseIntegrityException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new DatabaseIntegrityException("Failed to find " + entityClass.getSimpleName()
                    + " id=" + id + " in table '" + tableName + "': " + ex.getMessage(), ex);
        }
    }

    @Override
    public final List<T> getAllRecords() {
        log.debug("getAllRecords[0]: loading all {} records from table '{}'", entityClass.getSimpleName(), tableName);
        try {
            List<T> records = findAll();
            log.debug("getAllRecords[1]: loaded {} {} records", records.size(), entityClass.getSimpleName());
            return List.copyOf(records);
        } catch (DatabaseIntegrityException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new DatabaseIntegrityException("Failed to read " + entityClass.getSimpleName()
                    + " records from table '" + tableName + "': " + ex.getMessage(), ex);
        }
    }

    @Override
    public final void deleteAll() {
        log.debug("deleteAll[0]: deleting all {} records from table '{}'", entityClass.getSimpleName(), tableName);
        try {
            try (PreparedStatement ps = connection.prepareStatement("DELETE FROM " + tableName)) {
                int rows = ps.executeUpdate();
                log.info("deleteAll[1]: deleted {} {} records from '{}'", rows, entityClass.getSimpleName(), tableName);
            }
        } catch (DatabaseIntegrityException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new DatabaseIntegrityException("Failed to delete all " + entityClass.getSimpleName()
                    + " records from table '" + tableName + "': " + ex.getMessage(), ex);
        }
    }

    /**
     * Checks whether a row with the given identifier exists.
     *
     * @param id identifier
     * @return {@code true} when the row exists
     * @throws SQLException if the query fails
     */
    protected final boolean exists(long id) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT COUNT(*) FROM " + tableName + " WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1) > 0;
            }
        }
    }

    /**
     * Generates the next primary key value.
     *
     * @return next identifier
     * @throws SQLException if the sequence query fails
     */
    protected final long nextId() throws SQLException {
        long candidate;
        do {
            try (Statement st = connection.createStatement();
                 ResultSet rs = st.executeQuery("SELECT NEXT VALUE FOR " + tableName.toUpperCase() + "_SEQ")) {
                rs.next();
                candidate = rs.getLong(1);
            }
        } while (exists(candidate));
        return candidate;
    }

    /**
     * Reads a single row by identifier.
     *
     * @param id identifier
     * @return optional entity
     * @throws SQLException if the query fails
     */
    protected abstract Optional<T> findById(long id) throws SQLException;

    /**
     * Reads all rows from the table.
     *
     * @return list of entities
     * @throws SQLException if the query fails
     */
    protected abstract List<T> findAll() throws SQLException;

    /**
     * Inserts a new row.
     *
     * @param record entity to insert
     * @throws SQLException if the insert fails
     */
    protected abstract void insertRecord(T record) throws SQLException;

    /**
     * Updates an existing row.
     *
     * @param record entity with updated values
     * @throws SQLException if the update fails
     */
    protected abstract void updateRecordInternal(T record) throws SQLException;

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
            throw new DatabaseIntegrityException("Failed to read id of " + entityClass.getSimpleName()
                    + ": " + ex.getMessage(), ex);
        }
    }

    private void setRecordId(T record, long id) {
        try {
            idSetter.invoke(record, id);
        } catch (IllegalAccessException | InvocationTargetException ex) {
            throw new DatabaseIntegrityException("Failed to set id of " + entityClass.getSimpleName()
                    + ": " + ex.getMessage(), ex);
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
