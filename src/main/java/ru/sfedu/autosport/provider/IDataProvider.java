package ru.sfedu.autosport.provider;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Common CRUD contract for file-based data providers working with domain entities.
 * Implementations persist each entity type in its own data source and convert
 * records between Java objects and the file format.
 *
 * @param <T> domain entity type managed by the provider
 */
public interface IDataProvider<T> {

    /**
     * Initializes the data source: creates directories and an empty file with
     * format-specific header or root element when the file does not exist.
     */
    void initDataSource();

    /**
     * Saves a record. If the record identifier is {@code null}, a new identifier
     * is generated and assigned to the record. If a record with the same identifier
     * already exists, it is replaced.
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
     * @throws ru.sfedu.autosport.exception.EntityNotFoundException if the record does not exist
     */
    T updateRecord(T record);

    /**
     * Deletes the supplied record by its identifier.
     *
     * @param record record to delete
     * @return {@code true} when the record was found and deleted
     */
    boolean deleteRecord(T record);

    /**
     * Deletes a record by its identifier.
     *
     * @param id record identifier
     * @return {@code true} when the record was found and deleted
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
     * Returns all records stored in the data source.
     *
     * @return immutable list of records
     */
    List<T> getAllRecords();

    /**
     * Deletes all records while keeping the initialized data source.
     */
    void deleteAll();

    /**
     * Returns the path of the file where this provider stores records.
     *
     * @return absolute normalized path to the data source file
     */
    Path getDataSourcePath();

    /**
     * Returns the domain entity class managed by this provider.
     *
     * @return entity class
     */
    Class<T> getEntityClass();

    /**
     * Returns a human-readable description of the data source location.
     * File providers return the file path; database providers return the table and connection URL.
     *
     * @return data source description
     */
    default String getDataSourceDescription() {
        return getDataSourcePath().toString();
    }
}
