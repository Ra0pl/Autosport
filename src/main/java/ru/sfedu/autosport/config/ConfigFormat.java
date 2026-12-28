package ru.sfedu.autosport.config;

import java.util.Locale;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.exception.ConfigurationException;

/**
 * Supported environment configuration formats.
 */
public enum ConfigFormat {
    PROPERTIES(".properties"),
    YAML(".yml", ".yaml"),
    XML(".xml");

    private static final Logger log = LogManager.getLogger(ConfigFormat.class);

    private final String[] extensions;

    ConfigFormat(String... extensions) {
        this.extensions = extensions;
    }

    /**
     * Detects configuration format by the file extension.
     *
     * @param path configuration file path or resource name
     * @return detected format
     * @throws ConfigurationException if the extension is missing or unsupported
     */
    public static ConfigFormat fromPath(String path) {
        log.debug("fromPath[0]: detecting config format for path={}", path);
        try {
            if (path == null || path.isBlank()) {
                throw new ConfigurationException("Configuration path must not be blank");
            }
            String lower = path.toLowerCase(Locale.ROOT);
            for (ConfigFormat format : values()) {
                for (String extension : format.extensions) {
                    if (lower.endsWith(extension)) {
                        log.debug("fromPath[1]: detected format={} for path={}", format, path);
                        return format;
                    }
                }
            }
            throw new ConfigurationException("Unsupported configuration format: " + path);
        } catch (ConfigurationException ex) {
            log.error("fromPath[2]: {}", ex.getMessage(), ex);
            throw ex;
        }
    }
}
