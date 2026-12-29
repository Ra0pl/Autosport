package ru.sfedu.autosport.provider.jdbc;

import java.util.List;
import java.util.Optional;

/**
 * Contract for a JDBC-backed data provider operating on a single domain entity table.
 * Each implementation manages its own table with full CRUD, referential integrity checks
 * and domain-specific query methods.
 *
 * @param <T> domain entity type managed by the provider
 */
public interface JdbcDataProvider<T> {

    /**
     * Initializes the data source: creates the table and indexes if they do not exist.
     */
    void initDataSource();

    /**
     * Saves a record. If the identifier is {@code null} or {@code 0}, a new identifier
     * is generated. Otherwise the existing row is replaced.
     *
     * @param record record to save
     * @return saved record with an identifier
     */
    T saveRecord(T record);

    /**
     * Updates an existing record identified by its identifier.
     *
     * @param record record with an identifier and new field values
     * @return updated record
     * @throws ru.sfedu.autosport.exception.EntityNotFoundException if the row does not exist
     */
    T updateRecord(T record);

    /**
     * Deletes the supplied record by its identifier.
     *
     * @param record record to delete
     * @return {@code true} when the row was found and deleted
     */
    boolean deleteRecord(T record);

    /**
     * Deletes a record by its identifier.
     *
     * @param id record identifier
     * @return {@code true} when the row was found and deleted
     */
    boolean deleteRecord(long id);

    /**
     * Finds a record by its identifier.
     *
     * @param id record identifier
     * @return optional record
     */
    Optional<T> getRecordById(long id);

    /**
     * Returns all records stored in the table.
     *
     * @return immutable list of records
     */
    List<T> getAllRecords();

    /**
     * Deletes all records while keeping the table.
     */
    void deleteAll();

    /**
     * Returns the name of the database table managed by this provider.
     *
     * @return table name
     */
    String getTableName();

    /**
     * Returns the domain entity class managed by this provider.
     *
     * @return entity class
     */
    Class<T> getEntityClass();
}
