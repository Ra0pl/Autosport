package ru.sfedu.autosport.provider;

import java.util.Locale;
import ru.sfedu.autosport.Constants;
import ru.sfedu.autosport.exception.ConfigurationException;

/**
 * Supported relational database platforms for {@link JdbcDataProvider}.
 * The platform is selected through the {@code db.platform} configuration parameter.
 */
public enum DatabasePlatform {

    /** Embedded file-based H2 database stored in {@code data/db/autosport.mv.db}. */
    H2("h2", "org.h2.Driver", "CLOB", Constants.DEFAULT_H2_URL),

    /** MySQL database. */
    MYSQL("mysql", "com.mysql.cj.jdbc.Driver", "LONGTEXT", Constants.DEFAULT_MYSQL_URL);

    private final String code;
    private final String driverClassName;
    private final String payloadColumnType;
    private final String defaultUrl;

    DatabasePlatform(String code, String driverClassName, String payloadColumnType, String defaultUrl) {
        this.code = code;
        this.driverClassName = driverClassName;
        this.payloadColumnType = payloadColumnType;
        this.defaultUrl = defaultUrl;
    }

    /**
     * Returns the short platform code used in configuration files.
     *
     * @return platform code, for example {@code h2} or {@code mysql}
     */
    public String getCode() {
        return code;
    }

    /**
     * Returns the JDBC driver class name.
     *
     * @return JDBC driver class name
     */
    public String getDriverClassName() {
        return driverClassName;
    }

    /**
     * Returns the SQL type used for the JSON payload column on this platform.
     *
     * @return SQL type name
     */
    public String getPayloadColumnType() {
        return payloadColumnType;
    }

    /**
     * Returns the default JDBC URL for this platform.
     *
     * @return default JDBC URL
     */
    public String getDefaultUrl() {
        return defaultUrl;
    }

    /**
     * Resolves a platform from a configuration value.
     * Supports aliases {@code hsql}/{@code hsqldb} for H2 and {@code mariadb} for MySQL.
     *
     * @param value configured platform name, case-insensitive
     * @return matching platform
     * @throws ConfigurationException if the value is missing or unknown
     */
    public static DatabasePlatform fromName(String value) {
        if (value == null || value.isBlank()) {
            throw new ConfigurationException("Database platform must not be blank");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "h2", "hsql", "hsqldb" -> H2;
            case "mysql", "mariadb" -> MYSQL;
            default -> throw new ConfigurationException("Unsupported database platform: " + value);
        };
    }
}
