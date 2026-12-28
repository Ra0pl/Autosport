package ru.sfedu.autosport;

/**
 * Application-wide constants: JVM property names, configuration keys and defaults.
 */
public final class Constants {

    public static final String APP_NAME = "Autosport";

    /** System property that points to an environment configuration file. */
    public static final String CONFIG_PATH_PROPERTY = "config.path";

    /** Short alias for {@link #CONFIG_PATH_PROPERTY}. */
    public static final String CONFIG_PATH_PROPERTY_ALIAS = "config";

    /** Default configuration file used when no JVM property is supplied. */
    public static final String DEFAULT_CONFIG_PATH = "environment.properties";

    /** Default actor name written to audit/history records. */
    public static final String DEFAULT_ACTOR = "system";

    // Configuration keys shared by properties / YAML / XML files.
    public static final String APP_CURRENCY_KEY = "app.currency";
    public static final String APP_LANGUAGE_KEY = "app.language";
    public static final String TEAM_DEFAULT_BUDGET_LIMIT_KEY = "team.defaultBudgetLimit";
    public static final String TEAM_DEFAULT_CATEGORY_KEY = "team.defaultChampionshipCategory";
    public static final String DB_PLATFORM_KEY = "db.platform";
    public static final String DB_URL_KEY = "db.url";
    public static final String DB_USER_KEY = "db.user";
    public static final String DB_PASSWORD_KEY = "db.password";
    public static final String MONGO_URI_KEY = "mongo.uri";
    public static final String MONGO_DATABASE_KEY = "mongo.database";
    public static final String MONGO_COLLECTION_KEY = "mongo.collection";
    public static final String DATA_DIR_KEY = "data.dir";

    public static final String DEFAULT_APP_CURRENCY = "RUB";
    public static final String DEFAULT_APP_LANGUAGE = "ru";
    public static final String DEFAULT_TEAM_CATEGORY = "Touring";
    public static final double DEFAULT_TEAM_BUDGET_LIMIT = 10_000_000.0;
    public static final String DEFAULT_MONGO_URI = "mongodb://localhost:27017";
    public static final String DEFAULT_MONGO_DATABASE = "autosport";
    public static final String DEFAULT_MONGO_COLLECTION = "history";
    public static final long DEFAULT_MONGO_TIMEOUT_MS = 3_000L;
    public static final String DEFAULT_DATA_DIR = "data";
    public static final String DEFAULT_DB_PLATFORM = "h2";
    public static final String DEFAULT_H2_URL = "jdbc:h2:mem:autosport;DB_CLOSE_DELAY=-1";
    public static final String DEFAULT_MYSQL_URL = "jdbc:mysql://localhost:3306/autosport";
    public static final String DEFAULT_DB_USER = "sa";
    public static final String DEFAULT_DB_PASSWORD = "";

    private Constants() {
    }
}
