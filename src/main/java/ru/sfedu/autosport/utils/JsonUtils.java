package ru.sfedu.autosport.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.exception.ValidationException;

/**
 * JSON conversion helpers used for representing domain objects in the change history.
 */
public final class JsonUtils {

    private static final Logger log = LogManager.getLogger(JsonUtils.class);

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private JsonUtils() {
    }

    /**
     * Converts an object to its JSON-object representation (map of field names to values).
     * Dates are represented as ISO-8601 strings and enumerations as their names.
     *
     * @param object source object
     * @return JSON-like map representation
     * @throws ValidationException if the object is {@code null} or cannot be converted
     */
    public static Map<String, Object> objectToMap(Object object) {
        log.debug("objectToMap[0]: converting object of type={}",
                object == null ? null : object.getClass().getSimpleName());
        try {
            if (object == null) {
                throw new ValidationException("Object to convert to JSON map must not be null");
            }
            Map<String, Object> result = MAPPER.convertValue(object, MAP_TYPE);
            log.debug("objectToMap[1]: converted {} fields", result.size());
            return result;
        } catch (IllegalArgumentException ex) {
            log.error("objectToMap[err]: failed to convert object to map: {}", ex.getMessage(), ex);
            throw new ValidationException("Failed to convert object to JSON map: " + ex.getMessage(), ex);
        }
    }

    /**
     * Serializes an object to a JSON string.
     *
     * @param object source object
     * @return JSON string
     * @throws ValidationException if the object is {@code null} or cannot be serialized
     */
    public static String objectToJson(Object object) {
        log.debug("objectToJson[0]: serializing object of type={}",
                object == null ? null : object.getClass().getSimpleName());
        try {
            if (object == null) {
                throw new ValidationException("Object to serialize to JSON must not be null");
            }
            String json = MAPPER.writeValueAsString(object);
            log.debug("objectToJson[1]: serialized {} characters", json.length());
            return json;
        } catch (JsonProcessingException ex) {
            log.error("objectToJson[err]: failed to serialize object: {}", ex.getMessage(), ex);
            throw new ValidationException("Failed to serialize object to JSON: " + ex.getMessage(), ex);
        }
    }

    /**
     * Converts a JSON-object map back to an object of the requested class.
     *
     * @param map    JSON-like map representation
     * @param tClass target class
     * @param <T>    target type
     * @return restored object
     * @throws ValidationException if arguments are invalid or conversion fails
     */
    public static <T> T mapToObject(Map<String, Object> map, Class<T> tClass) {
        log.debug("mapToObject[0]: converting map to class={}", tClass == null ? null : tClass.getSimpleName());
        try {
            if (map == null) {
                throw new ValidationException("JSON map to convert must not be null");
            }
            if (tClass == null) {
                throw new ValidationException("Target class must not be null");
            }
            T result = MAPPER.convertValue(map, tClass);
            log.debug("mapToObject[1]: converted map to {}", tClass.getSimpleName());
            return result;
        } catch (IllegalArgumentException ex) {
            log.error("mapToObject[err]: failed to convert map to {}: {}",
                    tClass == null ? null : tClass.getSimpleName(), ex.getMessage(), ex);
            throw new ValidationException("Failed to convert JSON map to "
                    + (tClass == null ? "object" : tClass.getSimpleName()) + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Converts a JSON string back to an object of the requested class.
     *
     * @param json   JSON string
     * @param tClass target class
     * @param <T>    target type
     * @return restored object
     * @throws ValidationException if arguments are invalid or parsing fails
     */
    public static <T> T jsonToObject(String json, Class<T> tClass) {
        log.debug("jsonToObject[0]: parsing JSON to class={}", tClass == null ? null : tClass.getSimpleName());
        try {
            if (json == null || json.isBlank()) {
                throw new ValidationException("JSON string must not be blank");
            }
            if (tClass == null) {
                throw new ValidationException("Target class must not be null");
            }
            T result = MAPPER.readValue(json, tClass);
            log.debug("jsonToObject[1]: parsed JSON to {}", tClass.getSimpleName());
            return result;
        } catch (JsonProcessingException | IllegalArgumentException ex) {
            log.error("jsonToObject[err]: failed to parse JSON to {}: {}",
                    tClass == null ? null : tClass.getSimpleName(), ex.getMessage(), ex);
            throw new ValidationException("Failed to parse JSON to "
                    + (tClass == null ? "object" : tClass.getSimpleName()) + ": " + ex.getMessage(), ex);
        }
    }

    /**
     * Converts a list of JSON-object maps to a list of objects of the requested class.
     * This method is the inverse of converting a list of objects to JSON maps.
     *
     * @param map    list of JSON-like maps
     * @param tClass target element class
     * @param <T>    target element type
     * @return list of restored objects
     * @throws ValidationException if arguments are invalid or conversion fails
     */
    public static <T> List<T> jsonArrayToObjectList(List<Map<String, Object>> map, Class<T> tClass) {
        log.debug("jsonArrayToObjectList[0]: converting {} maps to class={}",
                map == null ? 0 : map.size(), tClass == null ? null : tClass.getSimpleName());
        try {
            if (map == null) {
                throw new ValidationException("List of JSON maps to convert must not be null");
            }
            if (tClass == null) {
                throw new ValidationException("Target class must not be null");
            }
            List<T> objects = MAPPER.convertValue(map,
                    MAPPER.getTypeFactory().constructCollectionType(ArrayList.class, tClass));
            log.debug("jsonArrayToObjectList[1]: converted {} objects of type {}",
                    objects.size(), tClass.getSimpleName());
            return objects;
        } catch (IllegalArgumentException ex) {
            log.error("jsonArrayToObjectList[err]: failed to convert maps to {}: {}",
                    tClass == null ? null : tClass.getSimpleName(), ex.getMessage(), ex);
            throw new ValidationException("Failed to convert JSON maps to "
                    + (tClass == null ? "objects" : tClass.getSimpleName() + " list") + ": "
                    + ex.getMessage(), ex);
        }
    }
}
