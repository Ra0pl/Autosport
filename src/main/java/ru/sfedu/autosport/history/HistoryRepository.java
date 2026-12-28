package ru.sfedu.autosport.history;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository abstraction for storing and querying object change history in MongoDB.
 */
public interface HistoryRepository {

    /**
     * Saves a history record.
     *
     * @param content history record to save
     * @return saved record with generated identifier when it was absent
     */
    HistoryContent save(HistoryContent content);

    /**
     * Finds a history record by its identifier.
     *
     * @param id record identifier
     * @return optional history record
     */
    Optional<HistoryContent> findById(String id);

    /**
     * Returns all history records ordered by creation date.
     *
     * @return immutable list of records
     */
    List<HistoryContent> findAll();

    /**
     * Returns the latest history records ordered from newest to oldest.
     *
     * @param limit maximum number of records
     * @return immutable list of latest records
     */
    List<HistoryContent> findLatest(int limit);

    /**
     * Finds history records of a specific domain class.
     *
     * @param className simple class name, for example {@code Team}
     * @return immutable list of records
     */
    List<HistoryContent> findByClassName(String className);

    /**
     * Finds history records that contain an object with the given identifier.
     *
     * @param objectId domain object identifier stored in {@code object.id}
     * @return immutable list of records
     */
    List<HistoryContent> findByObjectId(long objectId);

    /**
     * Finds history records for a specific class and domain object identifier.
     *
     * @param className simple class name
     * @param objectId  domain object identifier stored in {@code object.id}
     * @return immutable list of records
     */
    List<HistoryContent> findByClassNameAndObjectId(String className, long objectId);

    /**
     * Finds history records created by a specific service method.
     *
     * @param methodName service method name
     * @return immutable list of records
     */
    List<HistoryContent> findByMethodName(String methodName);

    /**
     * Finds history records by operation result status.
     *
     * @param status operation status
     * @return immutable list of records
     */
    List<HistoryContent> findByStatus(HistoryStatus status);

    /**
     * Finds history records performed by a specific actor.
     *
     * @param actor actor name
     * @return immutable list of records
     */
    List<HistoryContent> findByActor(String actor);

    /**
     * Finds history records created within an inclusive date-time range.
     * A {@code null} boundary means the range is unbounded on that side.
     *
     * @param from inclusive lower bound, may be {@code null}
     * @param to   inclusive upper bound, may be {@code null}
     * @return immutable list of records
     */
    List<HistoryContent> findByDateRange(LocalDateTime from, LocalDateTime to);

    /**
     * Returns the total number of history records.
     *
     * @return record count
     */
    long count();

    /**
     * Deletes a history record by identifier.
     *
     * @param id record identifier
     * @return {@code true} when a record was deleted
     */
    boolean deleteById(String id);

    /**
     * Deletes all history records.
     */
    void deleteAll();
}
