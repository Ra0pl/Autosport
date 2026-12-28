package ru.sfedu.autosport.history;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Entity-bean stored in MongoDB representing the state of a domain object after an operation.
 * The {@code object} field contains a JSON-like map representation of the entity state.
 */
public class HistoryContent {

    private String id;
    private String className;
    private LocalDateTime createdDate;
    private String actor;
    private String methodName;
    private Map<String, Object> object;
    private HistoryStatus status;

    /**
     * Creates an empty history record.
     */
    public HistoryContent() {
    }

    /**
     * Creates a fully populated history record.
     *
     * @param id          unique identifier (UUID string)
     * @param className   simple class name of the domain object
     * @param createdDate creation timestamp
     * @param actor       user or system that performed the operation
     * @param methodName  service method where the object participated
     * @param object      JSON-like state of the object after the operation
     * @param status      operation result status
     */
    public HistoryContent(String id, String className, LocalDateTime createdDate, String actor,
                          String methodName, Map<String, Object> object, HistoryStatus status) {
        this.id = id;
        this.className = className;
        this.createdDate = createdDate;
        this.actor = actor;
        this.methodName = methodName;
        this.object = object;
        this.status = status;
    }

    /**
     * Returns the unique identifier.
     *
     * @return UUID string identifier
     */
    public String getId() {
        return id;
    }

    /**
     * Sets the unique identifier.
     *
     * @param id UUID string identifier
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * Returns the simple class name of the recorded object.
     *
     * @return class name
     */
    public String getClassName() {
        return className;
    }

    /**
     * Sets the simple class name of the recorded object.
     *
     * @param className class name
     */
    public void setClassName(String className) {
        this.className = className;
    }

    /**
     * Returns the record creation timestamp.
     *
     * @return creation timestamp
     */
    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    /**
     * Sets the record creation timestamp.
     *
     * @param createdDate creation timestamp
     */
    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    /**
     * Returns the actor that performed the operation.
     *
     * @return actor name
     */
    public String getActor() {
        return actor;
    }

    /**
     * Sets the actor that performed the operation.
     *
     * @param actor actor name
     */
    public void setActor(String actor) {
        this.actor = actor;
    }

    /**
     * Returns the service method name where the object participated.
     *
     * @return method name
     */
    public String getMethodName() {
        return methodName;
    }

    /**
     * Sets the service method name where the object participated.
     *
     * @param methodName method name
     */
    public void setMethodName(String methodName) {
        this.methodName = methodName;
    }

    /**
     * Returns the JSON-like state of the object after the operation.
     *
     * @return map representation of the object state
     */
    public Map<String, Object> getObject() {
        return object;
    }

    /**
     * Sets the JSON-like state of the object after the operation.
     *
     * @param object map representation of the object state
     */
    public void setObject(Map<String, Object> object) {
        this.object = object;
    }

    /**
     * Returns the result status of the operation.
     *
     * @return history status
     */
    public HistoryStatus getStatus() {
        return status;
    }

    /**
     * Sets the result status of the operation.
     *
     * @param status history status
     */
    public void setStatus(HistoryStatus status) {
        this.status = status;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HistoryContent that)) {
            return false;
        }
        return Objects.equals(id, that.id)
                && Objects.equals(className, that.className)
                && Objects.equals(createdDate, that.createdDate)
                && Objects.equals(actor, that.actor)
                && Objects.equals(methodName, that.methodName)
                && Objects.equals(object, that.object)
                && status == that.status;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, className, createdDate, actor, methodName, object, status);
    }

    @Override
    public String toString() {
        Map<String, Object> copy = object == null ? null : new LinkedHashMap<>(object);
        return "HistoryContent{"
                + "id='" + id + '\''
                + ", className='" + className + '\''
                + ", createdDate=" + createdDate
                + ", actor='" + actor + '\''
                + ", methodName='" + methodName + '\''
                + ", object=" + copy
                + ", status=" + status
                + '}';
    }
}
