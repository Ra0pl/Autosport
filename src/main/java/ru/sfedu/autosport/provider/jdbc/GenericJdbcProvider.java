package ru.sfedu.autosport.provider.jdbc;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.exception.DatabaseIntegrityException;

/**
 * Reflection-based JDBC CRUD provider. Maps Java fields (camelCase) to database columns
 * (snake_case) and converts Java types (dates, enums, primitives, wrappers) to JDBC types.
 * Concrete providers normally only need to pass the entity class and table name; extra
 * columns and custom row instantiation can be handled through the protected hooks.
 *
 * @param <T> domain entity type managed by the provider
 */
public abstract class GenericJdbcProvider<T> extends AbstractJdbcDataProvider<T> {

    private static final Logger log = LogManager.getLogger(GenericJdbcProvider.class);

    private final List<Field> fields = new ArrayList<>();
    private final Map<String, Field> fieldsByColumn = new LinkedHashMap<>();
    private final List<String> fieldColumns = new ArrayList<>();

    /**
     * Creates a provider using the entity class hierarchy for column mapping.
     *
     * @param entityClass entity class
     * @param tableName   table name
     * @param connection  JDBC connection
     */
    protected GenericJdbcProvider(Class<T> entityClass, String tableName, Connection connection) {
        this(entityClass, tableName, connection, entityClass);
    }

    /**
     * Creates a provider using explicit field-source classes (useful for single-table inheritance).
     *
     * @param entityClass   entity class
     * @param tableName     table name
     * @param connection    JDBC connection
     * @param fieldSources  classes whose declared fields map to table columns
     */
    protected GenericJdbcProvider(Class<T> entityClass, String tableName, Connection connection,
                                  Class<?>... fieldSources) {
        super(entityClass, tableName, connection);
        for (Class<?> source : fieldSources) {
            collectFields(source);
        }
        for (Field field : fields) {
            field.setAccessible(true);
            String column = toSnakeCase(field.getName());
            fieldColumns.add(column);
            fieldsByColumn.put(column, field);
        }
        log.debug("GenericJdbcProvider[0]: {} mapped {} fields to table '{}'",
                entityClass.getSimpleName(), fields.size(), tableName);
    }

    /**
     * Returns extra columns stored besides reflected fields. Subclasses with discriminators
     * or extra metadata override this method.
     *
     * @return extra column names
     */
    protected List<String> extraColumns() {
        return List.of();
    }

    /**
     * Adds values for extra columns during insert/update.
     *
     * @param values map of column name to value
     * @param record entity
     * @throws SQLException if a value cannot be prepared
     */
    protected void putExtraValues(Map<String, Object> values, T record) throws SQLException {
        // no-op by default
    }

    /**
     * Applies extra column values after reflected fields have been mapped.
     *
     * @param rs     result set positioned on the current row
     * @param entity entity being populated
     * @throws SQLException if a column cannot be read
     */
    protected void applyExtraValues(ResultSet rs, T entity) throws SQLException {
        // no-op by default
    }

    /**
     * Instantiates an entity for the current result set row.
     *
     * @param rs result set positioned on the current row
     * @return new entity instance
     * @throws SQLException if instantiation fails or discriminator is invalid
     */
    protected T newEntity(ResultSet rs) throws SQLException {
        try {
            var constructor = getEntityClass().getDeclaredConstructor();
            constructor.setAccessible(true);
            return constructor.newInstance();
        } catch (ReflectiveOperationException ex) {
            throw new DatabaseIntegrityException("Failed to instantiate " + getEntityClass().getSimpleName(), ex);
        }
    }

    @Override
    public void initDataSource() {
        // Schema is initialized by H2Database.
    }

    @Override
    protected Optional<T> findById(long id) throws SQLException {
        String sql = "SELECT " + String.join(", ", allColumns()) + " FROM " + getTableName() + " WHERE id = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        }
    }

    @Override
    protected List<T> findAll() throws SQLException {
        String sql = "SELECT " + String.join(", ", allColumns()) + " FROM " + getTableName() + " ORDER BY id";
        try (PreparedStatement ps = getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<T> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    @Override
    protected void insertRecord(T record) throws SQLException {
        List<String> columns = allColumns();
        Map<String, Object> values = extractValues(record);
        String placeholders = String.join(", ", columns.stream().map(column -> "?").toList());
        String sql = "INSERT INTO " + getTableName() + " (" + String.join(", ", columns) + ") VALUES ("
                + placeholders + ")";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            int index = 1;
            for (String column : columns) {
                bindValue(ps, index++, values.get(column));
            }
            ps.executeUpdate();
        }
    }

    @Override
    protected void updateRecordInternal(T record) throws SQLException {
        List<String> columns = allColumns();
        List<String> updateColumns = columns.stream().filter(column -> !"id".equalsIgnoreCase(column)).toList();
        Map<String, Object> values = extractValues(record);
        String setClause = String.join(", ", updateColumns.stream().map(column -> column + " = ?").toList());
        String sql = "UPDATE " + getTableName() + " SET " + setClause + " WHERE id = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            int index = 1;
            for (String column : updateColumns) {
                bindValue(ps, index++, values.get(column));
            }
            ps.setLong(index, recordId(record));
            ps.executeUpdate();
        }
    }

    /**
     * Executes a parameterized SELECT over this provider's table and maps rows to entities.
     *
     * @param whereClause SQL condition without the {@code WHERE} keyword, may be empty
     * @param params      positional parameters for {@code ?} placeholders
     * @return list of entities ordered by id
     * @throws SQLException if the query fails
     */
    protected final List<T> findByCondition(String whereClause, Object... params) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT ")
                .append(String.join(", ", allColumns()))
                .append(" FROM ").append(getTableName());
        if (whereClause != null && !whereClause.isBlank()) {
            sql.append(" WHERE ").append(whereClause);
        }
        sql.append(" ORDER BY id");
        try (PreparedStatement ps = getConnection().prepareStatement(sql.toString())) {
            for (int i = 0; i < params.length; i++) {
                bindValue(ps, i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<T> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        }
    }

    /**
     * Returns all columns managed by this provider (extra columns first, then reflected fields).
     *
     * @return ordered list of column names
     */
    protected final List<String> allColumns() {
        List<String> columns = new ArrayList<>(extraColumns());
        columns.addAll(fieldColumns);
        return columns;
    }

    /**
     * Returns the entity field-to-column map.
     *
     * @return map of column name to reflected field
     */
    protected final Map<String, Field> getFieldsByColumn() {
        return fieldsByColumn;
    }

    private Map<String, Object> extractValues(T record) throws SQLException {
        Map<String, Object> values = new LinkedHashMap<>();
        for (String column : extraColumns()) {
            values.put(column, null);
        }
        values.put("id", readId(record));
        for (Map.Entry<String, Field> entry : fieldsByColumn.entrySet()) {
            values.put(entry.getKey(), readField(record, entry.getValue()));
        }
        putExtraValues(values, record);
        return values;
    }

    private Object readField(T record, Field field) {
        try {
            return field.get(record);
        } catch (IllegalAccessException | IllegalArgumentException ex) {
            // Inherited single-table fields not present on the concrete subclass -> NULL.
            return null;
        }
    }

    private Long readId(T record) {
        for (Field field : fieldsByColumn.values()) {
            if ("id".equals(field.getName())) {
                try {
                    Object value = field.get(record);
                    return value == null ? null : ((Number) value).longValue();
                } catch (IllegalAccessException ex) {
                    return null;
                }
            }
        }
        return null;
    }

    private long recordId(T record) {
        Long id = readId(record);
        if (id == null) {
            throw new DatabaseIntegrityException("Record id must not be null for " + getEntityClass().getSimpleName());
        }
        return id;
    }

    private T mapRow(ResultSet rs) throws SQLException {
        T entity = newEntity(rs);
        for (Map.Entry<String, Field> entry : fieldsByColumn.entrySet()) {
            String column = entry.getKey();
            Object value = rs.getObject(column);
            if (value == null) {
                continue;
            }
            setField(entity, entry.getValue(), value);
        }
        applyExtraValues(rs, entity);
        return entity;
    }

    private void setField(T entity, Field field, Object value) throws SQLException {
        try {
            Class<?> type = field.getType();
            Object converted = convertValue(value, type);
            if (converted != null) {
                field.set(entity, converted);
            }
        } catch (IllegalAccessException | IllegalArgumentException ex) {
            throw new DatabaseIntegrityException("Failed to map column " + field.getName() + " to "
                    + getEntityClass().getSimpleName() + ": " + ex.getMessage(), ex);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Object convertValue(Object value, Class<?> type) {
        if (value == null) {
            return null;
        }
        if (type == String.class) {
            return value.toString();
        }
        if (type == Long.class || type == long.class) {
            return ((Number) value).longValue();
        }
        if (type == Integer.class || type == int.class) {
            return ((Number) value).intValue();
        }
        if (type == Double.class || type == double.class) {
            return ((Number) value).doubleValue();
        }
        if (type == Boolean.class || type == boolean.class) {
            return value instanceof Boolean b ? b : Boolean.parseBoolean(value.toString());
        }
        if (type == LocalDate.class) {
            if (value instanceof Date date) {
                return date.toLocalDate();
            }
            if (value instanceof LocalDate localDate) {
                return localDate;
            }
            return LocalDate.parse(value.toString());
        }
        if (type == LocalDateTime.class) {
            if (value instanceof Timestamp timestamp) {
                return timestamp.toLocalDateTime();
            }
            if (value instanceof LocalDateTime localDateTime) {
                return localDateTime;
            }
            return LocalDateTime.parse(value.toString());
        }
        if (type.isEnum()) {
            return Enum.valueOf((Class<? extends Enum>) type, value.toString());
        }
        if (List.class.isAssignableFrom(type)) {
            List<Long> list = new ArrayList<>();
            String text = value.toString().trim();
            if (!text.isEmpty()) {
                for (String part : text.split(",")) {
                    String trimmed = part.trim();
                    if (!trimmed.isEmpty()) {
                        list.add(Long.parseLong(trimmed));
                    }
                }
            }
            return list;
        }
        return value;
    }

    private void bindValue(PreparedStatement ps, int index, Object value) throws SQLException {
        if (value == null) {
            ps.setObject(index, null);
        } else if (value instanceof String string) {
            ps.setString(index, string);
        } else if (value instanceof Long longValue) {
            ps.setLong(index, longValue);
        } else if (value instanceof Integer intValue) {
            ps.setInt(index, intValue);
        } else if (value instanceof Double doubleValue) {
            ps.setDouble(index, doubleValue);
        } else if (value instanceof Boolean booleanValue) {
            ps.setBoolean(index, booleanValue);
        } else if (value instanceof LocalDate localDate) {
            ps.setDate(index, Date.valueOf(localDate));
        } else if (value instanceof LocalDateTime localDateTime) {
            ps.setTimestamp(index, Timestamp.valueOf(localDateTime));
        } else if (value instanceof Enum<?> enumValue) {
            ps.setString(index, enumValue.name());
        } else if (value instanceof java.util.Collection<?> collection) {
            String joined = collection.stream()
                    .map(String::valueOf)
                    .collect(java.util.stream.Collectors.joining(","));
            ps.setString(index, joined);
        } else {
            ps.setObject(index, value);
        }
    }

    private void collectFields(Class<?> source) {
        List<Class<?>> hierarchy = new ArrayList<>();
        Class<?> current = source;
        while (current != null && current != Object.class) {
            hierarchy.add(0, current);
            current = current.getSuperclass();
        }
        for (Class<?> clazz : hierarchy) {
            for (Field field : clazz.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic()) {
                    continue;
                }
                if (fields.stream().anyMatch(existing -> existing.getName().equals(field.getName()))) {
                    continue;
                }
                fields.add(field);
            }
        }
    }

    private static String toSnakeCase(String name) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    result.append('_');
                }
                result.append(Character.toLowerCase(c));
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }
}
