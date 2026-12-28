package ru.sfedu.autosport.provider;

import java.nio.file.Path;
import ru.sfedu.autosport.config.ConfigManager;
import ru.sfedu.autosport.exception.ValidationException;

/**
 * Factory for creating file data providers for a domain entity and source format.
 */
public final class DataProviderFactory {

    private DataProviderFactory() {
    }

    /**
     * Creates a data provider for the requested format and entity class.
     *
     * @param type          data source format
     * @param entityClass   entity class
     * @param dataDirectory root data directory
     * @param <T>           entity type
     * @return configured data provider
     * @throws ValidationException if arguments are invalid
     */
    public static <T> IDataProvider<T> create(DataProviderType type, Class<T> entityClass, Path dataDirectory) {
        if (type == null) {
            throw new ValidationException("Data provider type must not be null");
        }
        return switch (type) {
            case CSV -> createCsv(entityClass, dataDirectory);
            case XML -> createXml(entityClass, dataDirectory);
        };
    }

    /**
     * Creates a CSV data provider for the entity class.
     *
     * @param entityClass   entity class
     * @param dataDirectory root data directory
     * @param <T>           entity type
     * @return CSV data provider
     * @throws ValidationException if arguments are invalid
     */
    public static <T> DataProviderCsv<T> createCsv(Class<T> entityClass, Path dataDirectory) {
        return new DataProviderCsv<>(entityClass, dataDirectory);
    }

    /**
     * Creates an XML data provider for the entity class.
     *
     * @param entityClass   entity class
     * @param dataDirectory root data directory
     * @param <T>           entity type
     * @return XML data provider
     * @throws ValidationException if arguments are invalid
     */
    public static <T> DataProviderXml<T> createXml(Class<T> entityClass, Path dataDirectory) {
        return new DataProviderXml<>(entityClass, dataDirectory);
    }

    /**
     * Creates a JDBC data provider using database settings from the environment configuration.
     *
     * @param entityClass   entity class
     * @param configManager loaded environment configuration
     * @param <T>           entity type
     * @return JDBC data provider
     * @throws ValidationException if arguments are invalid
     */
    public static <T> JdbcDataProvider<T> createJdbc(Class<T> entityClass, ConfigManager configManager) {
        return createJdbc(entityClass, DatabaseConfig.fromConfig(configManager));
    }

    /**
     * Creates a JDBC data provider using explicit database settings.
     *
     * @param entityClass   entity class
     * @param databaseConfig database settings
     * @param <T>           entity type
     * @return JDBC data provider
     * @throws ValidationException if arguments are invalid
     */
    public static <T> JdbcDataProvider<T> createJdbc(Class<T> entityClass, DatabaseConfig databaseConfig) {
        return new JdbcDataProvider<>(entityClass, databaseConfig);
    }
}
