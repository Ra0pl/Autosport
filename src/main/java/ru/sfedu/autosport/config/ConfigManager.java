package ru.sfedu.autosport.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.Constants;
import ru.sfedu.autosport.exception.ConfigurationException;

/**
 * Loads environment configuration from properties, YAML or XML files and provides typed access.
 * The path can be supplied with JVM properties {@code -Dconfig.path=...} or {@code -Dconfig=...};
 * otherwise {@code environment.properties} is used.
 */
public class ConfigManager {

    private static final Logger log = LogManager.getLogger(ConfigManager.class);

    private final String sourcePath;
    private final Map<String, String> values;

    private ConfigManager(String sourcePath, Map<String, String> values) {
        this.sourcePath = sourcePath;
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    /**
     * Loads configuration from the JVM property {@code config.path} (or its alias {@code config}),
     * falling back to {@link Constants#DEFAULT_CONFIG_PATH}.
     *
     * @return loaded configuration manager
     * @throws ConfigurationException if the configuration cannot be found or parsed
     */
    public static ConfigManager loadDefault() {
        log.debug("loadDefault[0]: resolving default configuration path");
        try {
            String path = System.getProperty(Constants.CONFIG_PATH_PROPERTY);
            if (path == null || path.isBlank()) {
                path = System.getProperty(Constants.CONFIG_PATH_PROPERTY_ALIAS);
            }
            if (path == null || path.isBlank()) {
                path = Constants.DEFAULT_CONFIG_PATH;
            }
            log.debug("loadDefault[1]: using configuration path={}", path);
            return load(path);
        } catch (ConfigurationException ex) {
            log.error("loadDefault[2]: failed to load default configuration: {}", ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Loads configuration from a filesystem path or, if the file does not exist, from a classpath resource.
     *
     * @param path path or resource name, format is detected by extension
     * @return loaded configuration manager
     * @throws ConfigurationException if the file is missing, has unsupported format or parsing fails
     */
    public static ConfigManager load(String path) {
        log.debug("load[0]: loading configuration from {}", path);
        try {
            if (path == null || path.isBlank()) {
                throw new ConfigurationException("Configuration path must not be blank");
            }
            ConfigFormat format = ConfigFormat.fromPath(path);
            ConfigReader reader = createReader(format);
            Map<String, String> values;
            Path file = Path.of(path);
            if (Files.exists(file)) {
                if (!Files.isRegularFile(file)) {
                    throw new ConfigurationException("Configuration path is not a regular file: " + path);
                }
                try (InputStream inputStream = Files.newInputStream(file)) {
                    values = reader.read(inputStream);
                }
                log.debug("load[1]: loaded {} parameters from file {}", values.size(), file.toAbsolutePath());
            } else {
                String resource = path.startsWith("/") ? path.substring(1) : path;
                InputStream resourceStream = ConfigManager.class.getClassLoader().getResourceAsStream(resource);
                if (resourceStream == null) {
                    throw new ConfigurationException("Configuration file not found: " + path);
                }
                try (InputStream inputStream = resourceStream) {
                    values = reader.read(inputStream);
                }
                log.debug("load[1]: loaded {} parameters from classpath resource {}", values.size(), resource);
            }
            return new ConfigManager(path, values);
        } catch (ConfigurationException ex) {
            log.error("load[2]: failed to load configuration {}: {}", path, ex.getMessage(), ex);
            throw ex;
        } catch (IOException ex) {
            log.error("load[3]: I/O error while loading configuration {}: {}", path, ex.getMessage(), ex);
            throw new ConfigurationException("I/O error while loading configuration: " + path, ex);
        }
    }

    /**
     * Creates a reader for the given configuration format.
     *
     * @param format configuration format
     * @return matching reader implementation
     * @throws ConfigurationException if the format is not supported
     */
    public static ConfigReader createReader(ConfigFormat format) {
        log.debug("createReader[0]: creating reader for format={}", format);
        if (format == null) {
            log.error("createReader[1]: format is null");
            throw new ConfigurationException("Configuration format must not be null");
        }
        return switch (format) {
            case PROPERTIES -> new PropertiesConfigReader();
            case YAML -> new YamlConfigReader();
            case XML -> new XmlConfigReader();
        };
    }

    /**
     * Returns the configuration source path.
     *
     * @return source path or resource name
     */
    public String getSourcePath() {
        return sourcePath;
    }

    /**
     * Returns all loaded parameters.
     *
     * @return unmodifiable map of parameters
     */
    public Map<String, String> asMap() {
        return values;
    }

    /**
     * Returns all parameter keys.
     *
     * @return unmodifiable key set
     */
    public Set<String> getKeys() {
        return values.keySet();
    }

    /**
     * Finds a parameter value.
     *
     * @param key parameter name
     * @return optional value
     */
    public Optional<String> find(String key) {
        log.debug("find[0]: lookup key={}", key);
        return Optional.ofNullable(values.get(key));
    }

    /**
     * Returns a required string parameter.
     *
     * @param key parameter name
     * @return parameter value
     * @throws ConfigurationException if the key is missing
     */
    public String getRequiredString(String key) {
        log.debug("getRequiredString[0]: lookup key={}", key);
        try {
            String value = values.get(key);
            if (value == null) {
                throw new ConfigurationException("Required configuration key is missing: " + key);
            }
            return value;
        } catch (ConfigurationException ex) {
            log.error("getRequiredString[1]: {}", ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Returns a string parameter or a default value.
     *
     * @param key          parameter name
     * @param defaultValue fallback value
     * @return configured or default value
     */
    public String getString(String key, String defaultValue) {
        log.debug("getString[0]: lookup key={}, default={}", key, defaultValue);
        String value = values.get(key);
        return value == null ? defaultValue : value;
    }

    /**
     * Returns an integer parameter or a default value.
     *
     * @param key          parameter name
     * @param defaultValue fallback value
     * @return configured or default value
     * @throws ConfigurationException if the configured value is not a valid integer
     */
    public int getInt(String key, int defaultValue) {
        log.debug("getInt[0]: lookup key={}, default={}", key, defaultValue);
        String value = values.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            log.error("getInt[1]: invalid integer for key={} value={}", key, value, ex);
            throw new ConfigurationException("Invalid integer value for key '" + key + "': " + value, ex);
        }
    }

    /**
     * Returns a long parameter or a default value.
     *
     * @param key          parameter name
     * @param defaultValue fallback value
     * @return configured or default value
     * @throws ConfigurationException if the configured value is not a valid long
     */
    public long getLong(String key, long defaultValue) {
        log.debug("getLong[0]: lookup key={}, default={}", key, defaultValue);
        String value = values.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            log.error("getLong[1]: invalid long for key={} value={}", key, value, ex);
            throw new ConfigurationException("Invalid long value for key '" + key + "': " + value, ex);
        }
    }

    /**
     * Returns a double parameter or a default value.
     *
     * @param key          parameter name
     * @param defaultValue fallback value
     * @return configured or default value
     * @throws ConfigurationException if the configured value is not a valid number
     */
    public double getDouble(String key, double defaultValue) {
        log.debug("getDouble[0]: lookup key={}, default={}", key, defaultValue);
        String value = values.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ex) {
            log.error("getDouble[1]: invalid double for key={} value={}", key, value, ex);
            throw new ConfigurationException("Invalid double value for key '" + key + "': " + value, ex);
        }
    }

    /**
     * Returns a boolean parameter or a default value.
     * Recognized true values are {@code true} and {@code 1}; false values are {@code false} and {@code 0}.
     *
     * @param key          parameter name
     * @param defaultValue fallback value
     * @return configured or default value
     * @throws ConfigurationException if the configured value is not a valid boolean
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        log.debug("getBoolean[0]: lookup key={}, default={}", key, defaultValue);
        String value = values.get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if ("true".equals(normalized) || "1".equals(normalized)) {
            return true;
        }
        if ("false".equals(normalized) || "0".equals(normalized)) {
            return false;
        }
        log.error("getBoolean[1]: invalid boolean for key={} value={}", key, value);
        throw new ConfigurationException("Invalid boolean value for key '" + key + "': " + value);
    }

    /**
     * Returns a comma-separated parameter as a list of non-blank trimmed strings.
     *
     * @param key parameter name
     * @return list of values, or an empty list when the key is missing or blank
     */
    public List<String> getList(String key) {
        log.debug("getList[0]: reading list for key={}", key);
        try {
            String value = values.get(key);
            if (value == null || value.isBlank()) {
                log.debug("getList[1]: key={} is not configured, returning empty list", key);
                return List.of();
            }
            List<String> result = Arrays.stream(value.split(","))
                    .map(String::trim)
                    .filter(item -> !item.isEmpty())
                    .collect(Collectors.toList());
            log.debug("getList[2]: loaded {} list items for key={}", result.size(), key);
            return Collections.unmodifiableList(result);
        } catch (RuntimeException ex) {
            log.error("getList[3]: failed to read list for key={}: {}", key, ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Reads all parameters under a prefix whose remaining suffix is an integer key.
     * For example, prefix {@code months.} turns {@code months.1=Январь} into key {@code 1}.
     *
     * @param prefix key prefix including the separator, for example {@code months.}
     * @return ordered map of integer keys to values
     * @throws ConfigurationException if the prefix is null or a matching key has a non-integer suffix
     */
    public Map<Integer, String> getIntKeyMap(String prefix) {
        log.debug("getIntKeyMap[0]: reading integer-keyed map with prefix={}", prefix);
        try {
            if (prefix == null) {
                throw new ConfigurationException("Key prefix must not be null");
            }
            Map<Integer, String> result = new TreeMap<>();
            for (Map.Entry<String, String> entry : values.entrySet()) {
                String key = entry.getKey();
                if (!key.startsWith(prefix) || key.length() == prefix.length()) {
                    continue;
                }
                String suffix = key.substring(prefix.length());
                try {
                    int intKey = Integer.parseInt(suffix);
                    result.put(intKey, entry.getValue());
                } catch (NumberFormatException ex) {
                    throw new ConfigurationException("Invalid integer key '" + key + "' for prefix '" + prefix + "'", ex);
                }
            }
            log.debug("getIntKeyMap[1]: loaded {} entries for prefix={}", result.size(), prefix);
            return Collections.unmodifiableMap(new LinkedHashMap<>(result));
        } catch (ConfigurationException ex) {
            log.error("getIntKeyMap[2]: {}", ex.getMessage(), ex);
            throw ex;
        }
    }
}
