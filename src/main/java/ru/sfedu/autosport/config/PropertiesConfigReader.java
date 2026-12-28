package ru.sfedu.autosport.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.exception.ConfigurationException;

/**
 * Utility that reads environment parameters from a {@code .properties} file.
 */
public class PropertiesConfigReader implements ConfigReader {

    private static final Logger log = LogManager.getLogger(PropertiesConfigReader.class);

    @Override
    public ConfigFormat getFormat() {
        return ConfigFormat.PROPERTIES;
    }

    /**
     * Reads Java properties from a UTF-8 stream.
     *
     * @param inputStream properties content
     * @return ordered key/value map
     * @throws IOException if the stream cannot be read
     */
    @Override
    public Map<String, String> read(InputStream inputStream) throws IOException {
        log.debug("read[0]: reading properties configuration");
        try {
            if (inputStream == null) {
                throw new ConfigurationException("Properties input stream must not be null");
            }
            Properties properties = new Properties();
            try (InputStreamReader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
            Map<String, String> result = new LinkedHashMap<>();
            for (String key : new TreeSet<>(properties.stringPropertyNames())) {
                result.put(key, properties.getProperty(key));
            }
            log.debug("read[1]: loaded {} properties", result.size());
            return result;
        } catch (ConfigurationException ex) {
            log.error("read[2]: {}", ex.getMessage(), ex);
            throw ex;
        }
    }
}
