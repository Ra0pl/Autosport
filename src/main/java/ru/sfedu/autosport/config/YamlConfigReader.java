package ru.sfedu.autosport.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.exception.ConfigurationException;

/**
 * Utility that reads environment parameters from a YAML file using Jackson.
 * Nested maps are flattened with dot notation ({@code team.defaultBudgetLimit}),
 * and scalar lists are joined into a comma-separated string ({@code planets}).
 */
public class YamlConfigReader implements ConfigReader {

    private static final Logger log = LogManager.getLogger(YamlConfigReader.class);

    private final ObjectMapper mapper = new ObjectMapper(new YAMLFactory());

    @Override
    public ConfigFormat getFormat() {
        return ConfigFormat.YAML;
    }

    /**
     * Reads a YAML stream and flattens its structure into dot-separated keys.
     *
     * @param inputStream YAML content
     * @return ordered key/value map
     * @throws IOException if YAML parsing fails
     */
    @Override
    public Map<String, String> read(InputStream inputStream) throws IOException {
        log.debug("read[0]: reading YAML configuration");
        try {
            if (inputStream == null) {
                throw new ConfigurationException("YAML input stream must not be null");
            }
            Map<String, Object> root = mapper.readValue(inputStream, new TypeReference<Map<String, Object>>() {
            });
            if (root == null) {
                throw new ConfigurationException("YAML configuration is empty");
            }
            Map<String, String> result = new LinkedHashMap<>();
            flatten("", root, result);
            log.debug("read[1]: loaded {} YAML parameters", result.size());
            return result;
        } catch (ConfigurationException ex) {
            log.error("read[2]: {}", ex.getMessage(), ex);
            throw ex;
        } catch (IOException ex) {
            log.error("read[3]: failed to parse YAML configuration: {}", ex.getMessage(), ex);
            throw new ConfigurationException("Failed to parse YAML configuration", ex);
        }
    }

    private void flatten(String prefix, Map<?, ?> source, Map<String, String> target) {
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            String key = prefix.isEmpty() ? String.valueOf(entry.getKey()) : prefix + "." + entry.getKey();
            flattenValue(key, entry.getValue(), target);
        }
    }

    private void flattenValue(String key, Object value, Map<String, String> target) {
        if (value instanceof Map<?, ?> nestedMap) {
            flatten(key, nestedMap, target);
        } else if (value instanceof Collection<?> collection) {
            StringBuilder joined = new StringBuilder();
            for (Object item : collection) {
                if (item instanceof Map<?, ?> || item instanceof Collection<?>) {
                    throw new ConfigurationException("Nested collections are not supported at key: " + key);
                }
                if (joined.length() > 0) {
                    joined.append(',');
                }
                if (item != null) {
                    joined.append(item);
                }
            }
            target.put(key, joined.toString());
        } else {
            target.put(key, value == null ? "" : String.valueOf(value));
        }
    }
}
