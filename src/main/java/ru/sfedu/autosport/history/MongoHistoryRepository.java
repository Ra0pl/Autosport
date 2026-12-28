package ru.sfedu.autosport.history;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.Document;
import org.bson.conversions.Bson;
import ru.sfedu.autosport.Constants;
import ru.sfedu.autosport.config.ConfigManager;
import ru.sfedu.autosport.exception.HistoryException;
import ru.sfedu.autosport.exception.ValidationException;

/**
 * MongoDB implementation of {@link HistoryRepository}.
 * History records are stored in a configurable database/collection as BSON documents with
 * the fields {@code _id}, {@code className}, {@code createdDate}, {@code actor},
 * {@code methodName}, {@code object} and {@code status}.
 * The MongoDB client is created lazily on the first storage operation.
 */
public class MongoHistoryRepository implements HistoryRepository, AutoCloseable {

    private static final Logger log = LogManager.getLogger(MongoHistoryRepository.class);

    private final String uri;
    private final String databaseName;
    private final String collectionName;
    private final long serverSelectionTimeoutMs;
    private final ZoneId zoneId = ZoneId.systemDefault();

    private MongoClient client;
    private MongoCollection<Document> collection;
    private boolean closed;

    /**
     * Creates a repository using the default collection name and timeout.
     *
     * @param uri          MongoDB connection URI
     * @param databaseName MongoDB database name
     */
    public MongoHistoryRepository(String uri, String databaseName) {
        this(uri, databaseName, Constants.DEFAULT_MONGO_COLLECTION, Constants.DEFAULT_MONGO_TIMEOUT_MS);
    }

    /**
     * Creates a repository with explicit collection name and server selection timeout.
     *
     * @param uri                    MongoDB connection URI
     * @param databaseName           MongoDB database name
     * @param collectionName         MongoDB collection name
     * @param serverSelectionTimeoutMs server selection timeout in milliseconds
     */
    public MongoHistoryRepository(String uri, String databaseName, String collectionName,
                                  long serverSelectionTimeoutMs) {
        this.uri = requireText(uri, "uri");
        this.databaseName = requireText(databaseName, "databaseName");
        this.collectionName = collectionName == null || collectionName.isBlank()
                ? Constants.DEFAULT_MONGO_COLLECTION : collectionName.trim();
        if (serverSelectionTimeoutMs <= 0) {
            throw new ValidationException("MongoDB server selection timeout must be positive");
        }
        this.serverSelectionTimeoutMs = serverSelectionTimeoutMs;
        log.debug("MongoHistoryRepository[0]: configured uri={}, database={}, collection={}",
                this.uri, this.databaseName, this.collectionName);
    }

    /**
     * Creates a repository using {@code mongo.uri}, {@code mongo.database} and
     * {@code mongo.collection} parameters from the environment configuration.
     *
     * @param configManager loaded environment configuration
     */
    public MongoHistoryRepository(ConfigManager configManager) {
        this(configManager == null ? null : configManager.getString(Constants.MONGO_URI_KEY,
                        Constants.DEFAULT_MONGO_URI),
                configManager == null ? null : configManager.getString(Constants.MONGO_DATABASE_KEY,
                        Constants.DEFAULT_MONGO_DATABASE),
                configManager == null ? null : configManager.getString(Constants.MONGO_COLLECTION_KEY,
                        Constants.DEFAULT_MONGO_COLLECTION),
                Constants.DEFAULT_MONGO_TIMEOUT_MS);
    }

    @Override
    public HistoryContent save(HistoryContent content) {
        log.debug("save[0]: saving history record for class={}",
                content == null ? null : content.getClassName());
        try {
            HistoryContent normalized = normalizeForSave(content);
            getCollection().insertOne(toDocument(normalized));
            log.info("save[1]: history id={} saved for {}.{} status={} actor={}",
                    normalized.getId(), normalized.getClassName(), normalized.getMethodName(),
                    normalized.getStatus(), normalized.getActor());
            return normalized;
        } catch (MongoException ex) {
            log.error("save[err]: failed to save history record: {}", ex.getMessage(), ex);
            throw new HistoryException("Failed to save history record to MongoDB: " + ex.getMessage(), ex);
        }
    }

    @Override
    public Optional<HistoryContent> findById(String id) {
        log.debug("findById[0]: id={}", id);
        try {
            String recordId = requireText(id, "id");
            Document document = getCollection().find(Filters.eq("_id", recordId)).first();
            Optional<HistoryContent> result = Optional.ofNullable(document).map(this::fromDocument);
            log.debug("findById[1]: id={} found={}", recordId, result.isPresent());
            return result;
        } catch (MongoException ex) {
            log.error("findById[err]: failed to find history record: {}", ex.getMessage(), ex);
            throw new HistoryException("Failed to find history record in MongoDB: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<HistoryContent> findAll() {
        log.debug("findAll[0]: returning all history records");
        List<HistoryContent> result = findWithFilter(new Document(),
                Sorts.ascending("createdDate", "_id"), 0);
        log.debug("findAll[1]: found {} history records", result.size());
        return result;
    }

    @Override
    public List<HistoryContent> findLatest(int limit) {
        log.debug("findLatest[0]: limit={}", limit);
        if (limit <= 0) {
            throw new ValidationException("History limit must be positive: " + limit);
        }
        List<HistoryContent> result = findWithFilter(new Document(),
                Sorts.descending("createdDate", "_id"), limit);
        log.debug("findLatest[1]: found {} latest history records", result.size());
        return result;
    }

    @Override
    public List<HistoryContent> findByClassName(String className) {
        log.debug("findByClassName[0]: className={}", className);
        try {
            String value = requireText(className, "className");
            return findWithFilter(Filters.eq("className", value),
                    Sorts.ascending("createdDate", "_id"), 0);
        } catch (MongoException ex) {
            log.error("findByClassName[err]: failed to query history: {}", ex.getMessage(), ex);
            throw new HistoryException("Failed to query history by class name: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<HistoryContent> findByObjectId(long objectId) {
        log.debug("findByObjectId[0]: objectId={}", objectId);
        try {
            return findWithFilter(objectIdFilter(objectId),
                    Sorts.ascending("createdDate", "_id"), 0);
        } catch (MongoException ex) {
            log.error("findByObjectId[err]: failed to query history: {}", ex.getMessage(), ex);
            throw new HistoryException("Failed to query history by object id: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<HistoryContent> findByClassNameAndObjectId(String className, long objectId) {
        log.debug("findByClassNameAndObjectId[0]: className={}, objectId={}", className, objectId);
        try {
            String value = requireText(className, "className");
            Bson filter = Filters.and(Filters.eq("className", value), objectIdFilter(objectId));
            return findWithFilter(filter, Sorts.ascending("createdDate", "_id"), 0);
        } catch (MongoException ex) {
            log.error("findByClassNameAndObjectId[err]: failed to query history: {}",
                    ex.getMessage(), ex);
            throw new HistoryException("Failed to query history by class and object id: "
                    + ex.getMessage(), ex);
        }
    }

    @Override
    public List<HistoryContent> findByMethodName(String methodName) {
        log.debug("findByMethodName[0]: methodName={}", methodName);
        try {
            String value = requireText(methodName, "methodName");
            return findWithFilter(Filters.eq("methodName", value),
                    Sorts.ascending("createdDate", "_id"), 0);
        } catch (MongoException ex) {
            log.error("findByMethodName[err]: failed to query history: {}", ex.getMessage(), ex);
            throw new HistoryException("Failed to query history by method name: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<HistoryContent> findByStatus(HistoryStatus status) {
        log.debug("findByStatus[0]: status={}", status);
        if (status == null) {
            throw new ValidationException("History status must not be null");
        }
        try {
            return findWithFilter(Filters.eq("status", status.name()),
                    Sorts.ascending("createdDate", "_id"), 0);
        } catch (MongoException ex) {
            log.error("findByStatus[err]: failed to query history: {}", ex.getMessage(), ex);
            throw new HistoryException("Failed to query history by status: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<HistoryContent> findByActor(String actor) {
        log.debug("findByActor[0]: actor={}", actor);
        try {
            String value = requireText(actor, "actor");
            return findWithFilter(Filters.eq("actor", value),
                    Sorts.ascending("createdDate", "_id"), 0);
        } catch (MongoException ex) {
            log.error("findByActor[err]: failed to query history: {}", ex.getMessage(), ex);
            throw new HistoryException("Failed to query history by actor: " + ex.getMessage(), ex);
        }
    }

    @Override
    public List<HistoryContent> findByDateRange(LocalDateTime from, LocalDateTime to) {
        log.debug("findByDateRange[0]: from={}, to={}", from, to);
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("History date range start must not be after its end");
        }
        List<Bson> conditions = new ArrayList<>();
        if (from != null) {
            conditions.add(Filters.gte("createdDate", toDate(from)));
        }
        if (to != null) {
            conditions.add(Filters.lte("createdDate", toDate(to)));
        }
        Bson filter = conditions.isEmpty() ? new Document() : Filters.and(conditions);
        try {
            return findWithFilter(filter, Sorts.ascending("createdDate", "_id"), 0);
        } catch (MongoException ex) {
            log.error("findByDateRange[err]: failed to query history: {}", ex.getMessage(), ex);
            throw new HistoryException("Failed to query history by date range: " + ex.getMessage(), ex);
        }
    }

    @Override
    public long count() {
        log.debug("count[0]: counting history records");
        try {
            long result = getCollection().countDocuments();
            log.debug("count[1]: {} history records", result);
            return result;
        } catch (MongoException ex) {
            log.error("count[err]: failed to count history records: {}", ex.getMessage(), ex);
            throw new HistoryException("Failed to count history records in MongoDB: " + ex.getMessage(), ex);
        }
    }

    @Override
    public boolean deleteById(String id) {
        log.debug("deleteById[0]: id={}", id);
        try {
            String recordId = requireText(id, "id");
            boolean deleted = getCollection().deleteOne(Filters.eq("_id", recordId)).getDeletedCount() > 0;
            log.info("deleteById[1]: id={} deleted={}", recordId, deleted);
            return deleted;
        } catch (MongoException ex) {
            log.error("deleteById[err]: failed to delete history record: {}", ex.getMessage(), ex);
            throw new HistoryException("Failed to delete history record from MongoDB: " + ex.getMessage(), ex);
        }
    }

    @Override
    public void deleteAll() {
        log.debug("deleteAll[0]: deleting all history records");
        try {
            long deleted = getCollection().deleteMany(new Document()).getDeletedCount();
            log.info("deleteAll[1]: deleted {} history records", deleted);
        } catch (MongoException ex) {
            log.error("deleteAll[err]: failed to delete history records: {}", ex.getMessage(), ex);
            throw new HistoryException("Failed to delete history records from MongoDB: " + ex.getMessage(), ex);
        }
    }

    /**
     * Closes the underlying MongoDB client if it was created.
     */
    @Override
    public synchronized void close() {
        if (client != null) {
            try {
                client.close();
                log.debug("close[0]: MongoDB history client closed");
            } catch (RuntimeException ex) {
                log.error("close[err]: failed to close MongoDB client: {}", ex.getMessage(), ex);
            } finally {
                client = null;
                collection = null;
                closed = true;
            }
        } else {
            closed = true;
        }
    }

    private synchronized MongoCollection<Document> getCollection() {
        if (closed) {
            throw new HistoryException("MongoDB history repository is already closed");
        }
        if (collection == null) {
            try {
                MongoClientSettings settings = MongoClientSettings.builder()
                        .applyConnectionString(new ConnectionString(uri))
                        .applyToClusterSettings(builder -> builder.serverSelectionTimeout(
                                serverSelectionTimeoutMs, TimeUnit.MILLISECONDS))
                        .build();
                client = MongoClients.create(settings);
                collection = client.getDatabase(databaseName).getCollection(collectionName);
                log.debug("getCollection[1]: MongoDB client initialized for database={}, collection={}",
                        databaseName, collectionName);
            } catch (RuntimeException ex) {
                log.error("getCollection[err]: failed to initialize MongoDB client for uri={}: {}",
                        uri, ex.getMessage(), ex);
                throw new HistoryException("Failed to initialize MongoDB client: " + ex.getMessage(), ex);
            }
        }
        return collection;
    }

    private List<HistoryContent> findWithFilter(Bson filter, Bson sort, int limit) {
        try {
            FindIterable<Document> documents = getCollection().find(filter).sort(sort);
            if (limit > 0) {
                documents = documents.limit(limit);
            }
            List<HistoryContent> result = new ArrayList<>();
            documents.forEach(document -> result.add(fromDocument(document)));
            return Collections.unmodifiableList(result);
        } catch (MongoException ex) {
            log.error("findWithFilter[err]: MongoDB query failed: {}", ex.getMessage(), ex);
            throw new HistoryException("MongoDB history query failed: " + ex.getMessage(), ex);
        }
    }

    private Bson objectIdFilter(long objectId) {
        if (objectId < Integer.MIN_VALUE || objectId > Integer.MAX_VALUE) {
            return Filters.eq("object.id", objectId);
        }
        return Filters.in("object.id", objectId, (int) objectId);
    }

    private HistoryContent normalizeForSave(HistoryContent content) {
        if (content == null) {
            throw new ValidationException("History content must not be null");
        }
        if (content.getId() == null || content.getId().isBlank()) {
            content.setId(UUID.randomUUID().toString());
        }
        requireText(content.getClassName(), "className");
        requireText(content.getMethodName(), "methodName");
        if (content.getStatus() == null) {
            throw new ValidationException("History status must not be null");
        }
        if (content.getActor() == null || content.getActor().isBlank()) {
            content.setActor(Constants.DEFAULT_ACTOR);
        }
        if (content.getCreatedDate() == null) {
            content.setCreatedDate(LocalDateTime.now());
        }
        content.setCreatedDate(content.getCreatedDate().truncatedTo(ChronoUnit.MILLIS));
        if (content.getObject() == null) {
            content.setObject(new LinkedHashMap<>());
        }
        return content;
    }

    private Document toDocument(HistoryContent content) {
        return new Document("_id", content.getId())
                .append("className", content.getClassName())
                .append("createdDate", toDate(content.getCreatedDate()))
                .append("actor", content.getActor())
                .append("methodName", content.getMethodName())
                .append("object", new Document(content.getObject()))
                .append("status", content.getStatus().name());
    }

    private HistoryContent fromDocument(Document document) {
        HistoryContent content = new HistoryContent();
        content.setId(document.getString("_id"));
        content.setClassName(document.getString("className"));
        Date createdDate = document.getDate("createdDate");
        if (createdDate != null) {
            content.setCreatedDate(LocalDateTime.ofInstant(createdDate.toInstant(), zoneId));
        }
        content.setActor(document.getString("actor"));
        content.setMethodName(document.getString("methodName"));
        content.setObject(toPlainMap(document.get("object")));
        String status = document.getString("status");
        content.setStatus(status == null ? null : HistoryStatus.valueOf(status));
        return content;
    }

    private Date toDate(LocalDateTime dateTime) {
        return Date.from(dateTime.atZone(zoneId).toInstant());
    }

    private Map<String, Object> toPlainMap(Object value) {
        if (!(value instanceof Map<?, ?> map)) {
            return new LinkedHashMap<>();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        map.forEach((key, item) -> result.put(String.valueOf(key), toPlainValue(item)));
        return result;
    }

    private Object toPlainValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            return toPlainMap(map);
        }
        if (value instanceof List<?> list) {
            List<Object> result = new ArrayList<>(list.size());
            list.forEach(item -> result.add(toPlainValue(item)));
            return result;
        }
        return value;
    }

    private String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Field '" + fieldName + "' must not be blank");
        }
        return value.trim();
    }

    @Override
    public String toString() {
        return "MongoHistoryRepository{"
                + "uri='" + uri + '\''
                + ", databaseName='" + databaseName + '\''
                + ", collectionName='" + collectionName + '\''
                + '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MongoHistoryRepository that)) {
            return false;
        }
        return Objects.equals(uri, that.uri)
                && Objects.equals(databaseName, that.databaseName)
                && Objects.equals(collectionName, that.collectionName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(uri, databaseName, collectionName);
    }
}
