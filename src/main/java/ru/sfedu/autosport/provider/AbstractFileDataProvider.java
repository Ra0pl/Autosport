package ru.sfedu.autosport.provider;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.exception.DataProviderException;
import ru.sfedu.autosport.exception.EntityNotFoundException;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.utils.JsonUtils;

/**
 * Base implementation of a file-backed {@link IDataProvider}.
 * A concrete provider only converts records to and from its file format; this class
 * implements CRUD operations, identifier handling, initialization and atomic file writes.
 * Each entity class is stored in a separate file:
 * {@code <data.dir>/<format-folder>/<EntitySimpleName>.<extension>}.
 *
 * @param <T> domain entity type managed by the provider
 */
public abstract class AbstractFileDataProvider<T> implements IDataProvider<T> {

    private final Logger log = LogManager.getLogger(getClass());

    private final Class<T> entityClass;
    private final DataProviderType providerType;
    private final Path dataDirectory;
    private final Path dataSourcePath;
    private final List<String> fieldNames;
    private final Method idGetter;
    private final Method idSetter;

    /**
     * Creates a file data provider for the given entity class.
     *
     * @param entityClass  entity class with a public no-argument constructor and {@code Long id}
     * @param providerType data source format
     * @param dataDirectory root data directory, for example {@code data}
     */
    protected AbstractFileDataProvider(Class<T> entityClass, DataProviderType providerType, Path dataDirectory) {
        if (entityClass == null) {
            throw new ValidationException("Entity class must not be null");
        }
        if (providerType == null) {
            throw new ValidationException("Data provider type must not be null");
        }
        if (dataDirectory == null) {
            throw new ValidationException("Data directory must not be null");
        }
        if (dataDirectory.toString().isBlank()) {
            throw new ValidationException("Data directory must not be blank");
        }
        this.entityClass = entityClass;
        this.providerType = providerType;
        this.dataDirectory = dataDirectory.toAbsolutePath().normalize();
        this.dataSourcePath = this.dataDirectory
                .resolve(providerType.getFolderName())
                .resolve(entityClass.getSimpleName() + "." + providerType.getExtension());
        this.fieldNames = resolveFieldNames(entityClass);
        this.idGetter = resolveIdGetter(entityClass);
        this.idSetter = resolveIdSetter(entityClass);
        log.debug("AbstractFileDataProvider[0]: {} provider for {} uses data source {}",
                providerType, entityClass.getSimpleName(), dataSourcePath);
    }

    /**
     * Reads all records from the given file. Exceptions are wrapped by the base class.
     *
     * @param file data source file
     * @return records read from the file
     * @throws Exception if the file cannot be read or parsed
     */
    protected abstract List<T> readRecords(Path file) throws Exception;

    /**
     * Writes all records to the given file. Exceptions are wrapped by the base class.
     *
     * @param file    target file
     * @param records records to write
     * @throws Exception if the file cannot be written
     */
    protected abstract void writeRecords(Path file, List<T> records) throws Exception;

    @Override
    public synchronized void initDataSource() {
        log.debug("initDataSource[0]: initializing {} data source {}", providerType, dataSourcePath);
        try {
            if (Files.exists(dataSourcePath) && Files.size(dataSourcePath) > 0) {
                log.debug("initDataSource[1]: data source {} already exists", dataSourcePath);
                return;
            }
        } catch (IOException ex) {
            throw new DataProviderException("Failed to inspect data source " + dataSourcePath, ex);
        }
        writeAll(List.of());
        log.info("initDataSource[1]: initialized {} data source at {}", providerType, dataSourcePath);
    }

    @Override
    public synchronized T saveRecord(T record) {
        log.debug("saveRecord[0]: saving {} record to {}", entityClass.getSimpleName(), dataSourcePath);
        validateRecord(record);
        try {
            List<T> records = readAllInternal();
            Long id = getRecordId(record);
            if (id == null) {
                id = nextId(records);
                setRecordId(record, id);
                records.add(record);
                log.debug("saveRecord[1]: generated id={} for {}", id, entityClass.getSimpleName());
            } else {
                int index = indexOf(records, id);
                if (index >= 0) {
                    records.set(index, record);
                    log.debug("saveRecord[1]: replaced {} record id={}", entityClass.getSimpleName(), id);
                } else {
                    records.add(record);
                    log.debug("saveRecord[1]: appended {} record id={}", entityClass.getSimpleName(), id);
                }
            }
            writeAll(records);
            log.info("saveRecord[2]: {} record id={} saved to {}", entityClass.getSimpleName(), id,
                    dataSourcePath);
            return record;
        } catch (ValidationException | EntityNotFoundException | DataProviderException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new DataProviderException("Failed to save " + entityClass.getSimpleName()
                    + " record to " + dataSourcePath + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public synchronized T updateRecord(T record) {
        log.debug("updateRecord[0]: updating {} record in {}", entityClass.getSimpleName(), dataSourcePath);
        validateRecord(record);
        Long id = getRecordId(record);
        if (id == null) {
            throw new ValidationException("Record id must not be null for update in "
                    + entityClass.getSimpleName());
        }
        try {
            List<T> records = readAllInternal();
            int index = indexOf(records, id);
            if (index < 0) {
                throw new EntityNotFoundException(entityClass.getSimpleName() + " record with id=" + id
                        + " was not found in " + dataSourcePath);
            }
            records.set(index, record);
            writeAll(records);
            log.info("updateRecord[1]: {} record id={} updated in {}", entityClass.getSimpleName(), id,
                    dataSourcePath);
            return record;
        } catch (ValidationException | EntityNotFoundException | DataProviderException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new DataProviderException("Failed to update " + entityClass.getSimpleName()
                    + " record id=" + id + " in " + dataSourcePath + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public synchronized boolean deleteRecord(T record) {
        log.debug("deleteRecord[0]: deleting record from {}", dataSourcePath);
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
        log.debug("deleteRecord[1]: deleting {} record id={} from {}", entityClass.getSimpleName(), id,
                dataSourcePath);
        try {
            List<T> records = readAllInternal();
            int index = indexOf(records, id);
            if (index < 0) {
                log.info("deleteRecord[2]: {} record id={} was not found in {}", entityClass.getSimpleName(),
                        id, dataSourcePath);
                return false;
            }
            records.remove(index);
            writeAll(records);
            log.info("deleteRecord[2]: {} record id={} deleted from {}", entityClass.getSimpleName(), id,
                    dataSourcePath);
            return true;
        } catch (ValidationException | DataProviderException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new DataProviderException("Failed to delete " + entityClass.getSimpleName()
                    + " record id=" + id + " from " + dataSourcePath + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public synchronized Optional<T> getRecordById(long id) {
        log.debug("getRecordById[0]: looking up {} record id={} in {}", entityClass.getSimpleName(), id,
                dataSourcePath);
        try {
            List<T> records = readAllInternal();
            Optional<T> result = records.stream()
                    .filter(record -> Objects.equals(getRecordId(record), id))
                    .findFirst();
            log.debug("getRecordById[1]: {} record id={} found={}", entityClass.getSimpleName(), id,
                    result.isPresent());
            return result;
        } catch (ValidationException | DataProviderException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new DataProviderException("Failed to find " + entityClass.getSimpleName()
                    + " record id=" + id + " in " + dataSourcePath + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public synchronized List<T> getAllRecords() {
        log.debug("getAllRecords[0]: loading all {} records from {}", entityClass.getSimpleName(),
                dataSourcePath);
        try {
            List<T> records = readAllInternal();
            log.debug("getAllRecords[1]: loaded {} {} records", records.size(), entityClass.getSimpleName());
            return List.copyOf(records);
        } catch (ValidationException | DataProviderException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new DataProviderException("Failed to read " + entityClass.getSimpleName()
                    + " records from " + dataSourcePath + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public synchronized void deleteAll() {
        log.debug("deleteAll[0]: deleting all {} records from {}", entityClass.getSimpleName(),
                dataSourcePath);
        try {
            writeAll(List.of());
            log.info("deleteAll[1]: all {} records deleted from {}", entityClass.getSimpleName(),
                    dataSourcePath);
        } catch (DataProviderException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new DataProviderException("Failed to delete all " + entityClass.getSimpleName()
                    + " records from " + dataSourcePath + ": " + ex.getMessage(), ex);
        }
    }

    @Override
    public Path getDataSourcePath() {
        return dataSourcePath;
    }

    @Override
    public Class<T> getEntityClass() {
        return entityClass;
    }

    /**
     * Returns the format used by this provider.
     *
     * @return provider type
     */
    public DataProviderType getProviderType() {
        return providerType;
    }

    /**
     * Returns the configured root data directory.
     *
     * @return absolute normalized data directory
     */
    public Path getDataDirectory() {
        return dataDirectory;
    }

    /**
     * Returns the ordered field names used as columns or XML fields.
     *
     * @return immutable list of entity property names
     */
    public List<String> getFieldNames() {
        return fieldNames;
    }

    /**
     * Converts an entity to a map of property names to values.
     *
     * @param record entity
     * @return JSON-like map representation
     */
    protected final Map<String, Object> toMap(T record) {
        return JsonUtils.objectToMap(record);
    }

    /**
     * Converts string values read from a file back to an entity, coercing dates,
     * enumerations, numbers and booleans through Jackson.
     *
     * @param values map of property names to raw string values
     * @return restored entity
     */
    protected final T fromStringMap(Map<String, String> values) {
        Map<String, Object> typed = new LinkedHashMap<>();
        values.forEach((key, value) -> typed.put(key, value == null || value.isEmpty() ? null : value));
        return JsonUtils.mapToObject(typed, entityClass);
    }

    /**
     * Converts a property value to its file representation.
     *
     * @param value property value
     * @return string representation or {@code null}
     */
    protected final String valueToString(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof String string ? string : String.valueOf(value);
    }

    private List<T> readAllInternal() {
        ensureInitialized();
        try {
            List<T> records = readRecords(dataSourcePath);
            return records == null ? new ArrayList<>() : new ArrayList<>(records);
        } catch (DataProviderException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DataProviderException("Failed to read " + entityClass.getSimpleName()
                    + " data source " + dataSourcePath + ": " + ex.getMessage(), ex);
        }
    }

    private void ensureInitialized() {
        try {
            if (!Files.exists(dataSourcePath) || Files.size(dataSourcePath) == 0) {
                initDataSource();
            }
        } catch (IOException ex) {
            throw new DataProviderException("Failed to inspect data source " + dataSourcePath, ex);
        }
    }

    private void writeAll(List<T> records) {
        String fileName = dataSourcePath.getFileName().toString();
        Path parent = dataSourcePath.getParent();
        Path tempFile = null;
        try {
            Files.createDirectories(parent);
            tempFile = Files.createTempFile(parent, fileName + "-", ".tmp");
            writeRecords(tempFile, records);
            try {
                Files.move(tempFile, dataSourcePath, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tempFile, dataSourcePath, StandardCopyOption.REPLACE_EXISTING);
            }
            log.debug("writeAll[1]: wrote {} {} records to {}", records.size(),
                    entityClass.getSimpleName(), dataSourcePath);
        } catch (DataProviderException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new DataProviderException("Failed to write " + entityClass.getSimpleName()
                    + " data source " + dataSourcePath + ": " + ex.getMessage(), ex);
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ex) {
                    log.warn("writeAll[err]: failed to delete temporary file {}: {}",
                            tempFile, ex.getMessage(), ex);
                }
            }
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

    private long nextId(List<T> records) {
        return records.stream()
                .map(this::getRecordId)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .map(max -> max + 1)
                .orElse(1L);
    }

    private int indexOf(List<T> records, long id) {
        for (int i = 0; i < records.size(); i++) {
            Long recordId = getRecordId(records.get(i));
            if (recordId != null && recordId.longValue() == id) {
                return i;
            }
        }
        return -1;
    }

    private static <T> List<String> resolveFieldNames(Class<T> entityClass) {
        try {
            T sample = entityClass.getDeclaredConstructor().newInstance();
            List<String> names = List.copyOf(JsonUtils.objectToMap(sample).keySet());
            if (!names.contains("id")) {
                throw new ValidationException("Entity " + entityClass.getSimpleName()
                        + " must expose an 'id' property");
            }
            return names;
        } catch (ValidationException ex) {
            throw ex;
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
