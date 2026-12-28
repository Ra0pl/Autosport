package ru.sfedu.autosport.provider;

import java.util.Locale;
import ru.sfedu.autosport.Constants;
import ru.sfedu.autosport.config.ConfigManager;
import ru.sfedu.autosport.exception.ValidationException;

/**
 * JDBC connection settings loaded from environment configuration.
 * The database platform is selected with {@code db.platform}; connection parameters
 * are read from {@code db.url}, {@code db.user} and {@code db.password}.
 */
public final class DatabaseConfig {

    private final DatabasePlatform platform;
    private final String url;
    private final String user;
    private final String password;

    /**
     * Creates database settings.
     *
     * @param platform database platform
     * @param url      JDBC URL
     * @param user     database user
     * @param password database password
     * @throws ValidationException if platform or URL is missing
     */
    public DatabaseConfig(DatabasePlatform platform, String url, String user, String password) {
        if (platform == null) {
            throw new ValidationException("Database platform must not be null");
        }
        if (url == null || url.isBlank()) {
            throw new ValidationException("Database URL must not be blank");
        }
        this.platform = platform;
        this.url = url.trim();
        this.user = user == null ? "" : user;
        this.password = password == null ? "" : password;
    }

    /**
     * Loads database settings from the environment configuration.
     *
     * @param configManager loaded configuration
     * @return database configuration
     * @throws ValidationException if the configuration manager is {@code null}
     */
    public static DatabaseConfig fromConfig(ConfigManager configManager) {
        if (configManager == null) {
            throw new ValidationException("Config manager must not be null");
        }
        DatabasePlatform platform = DatabasePlatform.fromName(
                configManager.getString(Constants.DB_PLATFORM_KEY, Constants.DEFAULT_DB_PLATFORM));
        String url = configManager.getString(Constants.DB_URL_KEY, platform.getDefaultUrl());
        if (url == null || url.isBlank()) {
            url = platform.getDefaultUrl();
        }
        String user = configManager.getString(Constants.DB_USER_KEY, Constants.DEFAULT_DB_USER);
        String password = configManager.getString(Constants.DB_PASSWORD_KEY, Constants.DEFAULT_DB_PASSWORD);
        return new DatabaseConfig(platform, url, user, password);
    }

    /**
     * Creates a copy of these settings with another platform override.
     * When the configured URL belongs to the old platform, the default URL of the new
     * platform is used; otherwise the explicit URL is preserved.
     *
     * @param newPlatform platform to select
     * @return configuration for the requested platform
     */
    public DatabaseConfig withPlatform(DatabasePlatform newPlatform) {
        if (newPlatform == null) {
            throw new ValidationException("Database platform must not be null");
        }
        String targetUrl = url;
        if (newPlatform != platform) {
            if (url.startsWith("jdbc:h2:") && newPlatform == DatabasePlatform.MYSQL) {
                targetUrl = newPlatform.getDefaultUrl();
            } else if (url.startsWith("jdbc:mysql:") && newPlatform == DatabasePlatform.H2) {
                targetUrl = newPlatform.getDefaultUrl();
            }
        }
        return new DatabaseConfig(newPlatform, targetUrl, user, password);
    }

    public DatabasePlatform getPlatform() {
        return platform;
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }

    public String getPassword() {
        return password;
    }

    /**
     * Returns the SQL table name assigned to an entity class.
     * The name is prefixed to avoid collisions with reserved words and system tables.
     *
     * @param entityClass entity class
     * @return table name
     */
    public String tableName(Class<?> entityClass) {
        if (entityClass == null) {
            throw new ValidationException("Entity class must not be null");
        }
        return "autosport_" + entityClass.getSimpleName().toLowerCase(Locale.ROOT);
    }
}
