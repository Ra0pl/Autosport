package ru.sfedu.autosport.history;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.UUID;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.Constants;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.utils.JsonUtils;

/**
 * Builds {@link HistoryContent} records from domain objects and stores them via a
 * {@link HistoryRepository}. The actor defaults to {@link Constants#DEFAULT_ACTOR}.
 */
public class HistoryService {

    private static final Logger log = LogManager.getLogger(HistoryService.class);

    private final HistoryRepository repository;
    private final String actor;

    /**
     * Creates a history service with the default actor.
     *
     * @param repository history repository
     */
    public HistoryService(HistoryRepository repository) {
        this(repository, Constants.DEFAULT_ACTOR);
    }

    /**
     * Creates a history service with an explicit actor name.
     *
     * @param repository history repository
     * @param actor      actor name, defaults to {@link Constants#DEFAULT_ACTOR} when blank
     */
    public HistoryService(HistoryRepository repository, String actor) {
        if (repository == null) {
            throw new ValidationException("History repository must not be null");
        }
        this.repository = repository;
        this.actor = actor == null || actor.isBlank() ? Constants.DEFAULT_ACTOR : actor.trim();
        log.debug("HistoryService[0]: created with actor={} and repository={}", this.actor, repository);
    }

    /**
     * Records the state of an object after an operation in the history repository.
     *
     * @param methodName service method where the object participated
     * @param entity     recorded object; {@code null} is stored as class {@code Unknown} with empty state
     * @param status     operation result status
     * @return saved history record
     * @throws ValidationException if method name or status is invalid
     */
    public HistoryContent record(String methodName, Object entity, HistoryStatus status) {
        log.debug("record[0]: methodName={}, entityType={}, status={}",
                methodName, entity == null ? null : entity.getClass().getSimpleName(), status);
        try {
            if (methodName == null || methodName.isBlank()) {
                throw new ValidationException("History method name must not be blank");
            }
            if (status == null) {
                throw new ValidationException("History status must not be null");
            }
            HistoryContent content = new HistoryContent();
            content.setId(UUID.randomUUID().toString());
            content.setClassName(entity == null ? "Unknown" : entity.getClass().getSimpleName());
            content.setCreatedDate(LocalDateTime.now());
            content.setActor(actor);
            content.setMethodName(methodName.trim());
            content.setObject(entity == null
                    ? new LinkedHashMap<>()
                    : JsonUtils.objectToMap(entity));
            content.setStatus(status);
            HistoryContent saved = repository.save(content);
            log.info("record[1]: history id={} saved for {}.{} status={} actor={}",
                    saved.getId(), saved.getClassName(), saved.getMethodName(), status, actor);
            return saved;
        } catch (RuntimeException ex) {
            log.error("record[err]: failed to record history for {}: {}", methodName, ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Records a successful operation.
     *
     * @param methodName service method name
     * @param entity     recorded object
     * @return saved history record
     */
    public HistoryContent recordSuccess(String methodName, Object entity) {
        return record(methodName, entity, HistoryStatus.SUCCESS);
    }

    /**
     * Records a failed operation.
     *
     * @param methodName service method name
     * @param entity     recorded object
     * @return saved history record
     */
    public HistoryContent recordFault(String methodName, Object entity) {
        return record(methodName, entity, HistoryStatus.FAULT);
    }

    /**
     * Returns the history repository used by this service.
     *
     * @return history repository
     */
    public HistoryRepository getRepository() {
        return repository;
    }

    /**
     * Returns the actor name written to history records.
     *
     * @return actor name
     */
    public String getActor() {
        return actor;
    }
}
