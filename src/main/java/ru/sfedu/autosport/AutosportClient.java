package ru.sfedu.autosport;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.sfedu.autosport.config.ConfigManager;
import ru.sfedu.autosport.history.HistoryRepository;
import ru.sfedu.autosport.history.MongoHistoryRepository;
import ru.sfedu.autosport.provider.DataProviderFactory;
import ru.sfedu.autosport.provider.DataProviderType;
import ru.sfedu.autosport.provider.DatabaseConfig;
import ru.sfedu.autosport.provider.IDataProvider;
import ru.sfedu.autosport.provider.JdbcDataProvider;
import ru.sfedu.autosport.service.AutosportService;
import ru.sfedu.autosport.utils.CollectionUtils;
import ru.sfedu.autosport.utils.FileUtils;

/**
 * Public API entry point of the Autosport library.
 * The client wires together logging, environment configuration, MongoDB object history
 * and business logic.
 */
public class AutosportClient implements AutoCloseable {

    private static final Logger log = LogManager.getLogger(AutosportClient.class);

    private final ConfigManager configManager;
    private final MongoHistoryRepository historyRepository;
    private final AutosportService service;
    private final Path dataDirectory;

    /**
     * Creates the client, loads environment configuration and logs startup information.
     */
    public AutosportClient() {
        this(ConfigManager.loadDefault());
    }

    /**
     * Creates the client with an explicit configuration path.
     *
     * @param configPath path to a properties, YAML or XML configuration file
     */
    public AutosportClient(String configPath) {
        this(ConfigManager.load(configPath));
    }

    private AutosportClient(ConfigManager configManager) {
        log.debug("AutosportClient[0]: starting application.........");
        this.configManager = configManager;
        log.info("Configuration loaded from '{}' ({} parameters)",
                configManager.getSourcePath(), configManager.asMap().size());
        this.historyRepository = createHistoryRepository(configManager);
        this.service = new AutosportService(historyRepository);
        this.dataDirectory = resolveDataDirectory(configManager);
        log.info("File data providers configured: csv={}, xml={}",
                dataDirectory.resolve("csv"), dataDirectory.resolve("xml"));
        logBasicSystemInfo();
    }

    private Path resolveDataDirectory(ConfigManager configManager) {
        String configured = configManager.getString(Constants.DATA_DIR_KEY, Constants.DEFAULT_DATA_DIR);
        if (configured == null || configured.isBlank()) {
            configured = Constants.DEFAULT_DATA_DIR;
        }
        return Path.of(configured.trim()).toAbsolutePath().normalize();
    }

    private MongoHistoryRepository createHistoryRepository(ConfigManager configManager) {
        try {
            MongoHistoryRepository repository = new MongoHistoryRepository(configManager);
            log.info("MongoDB history repository configured: {}", repository);
            return repository;
        } catch (RuntimeException ex) {
            log.warn("MongoDB object history is disabled because its configuration is invalid: {}",
                    ex.getMessage());
            return null;
        }
    }

    /**
     * Returns the MongoDB history repository when it is configured.
     *
     * @return optional history repository
     */
    public Optional<HistoryRepository> getHistoryRepository() {
        return Optional.ofNullable(historyRepository);
    }

    /**
     * Closes the underlying MongoDB client, if it was opened.
     */
    @Override
    public void close() {
        if (historyRepository != null) {
            historyRepository.close();
        }
    }

    /**
     * Returns the loaded environment configuration manager.
     *
     * @return configuration manager
     */
    public ConfigManager getConfigManager() {
        return configManager;
    }

    /**
     * Returns the business logic service used by this client.
     *
     * @return autosport service
     */
    public AutosportService getService() {
        return service;
    }

    /**
     * Returns the absolute root directory for file data providers.
     * CSV files are stored in {@code <dataDir>/csv} and XML files in {@code <dataDir>/xml}.
     *
     * @return absolute normalized data directory
     */
    public Path getDataDirectory() {
        return dataDirectory;
    }

    /**
     * Creates a file data provider for the requested format and entity class.
     *
     * @param type        file format (CSV or XML)
     * @param entityClass entity class
     * @param <T>         entity type
     * @return configured file data provider
     */
    public <T> IDataProvider<T> createDataProvider(DataProviderType type, Class<T> entityClass) {
        log.debug("createDataProvider[0]: type={}, entity={}",
                type, entityClass == null ? null : entityClass.getSimpleName());
        return DataProviderFactory.create(type, entityClass, dataDirectory);
    }

    /**
     * Creates a CSV data provider for the given domain entity class.
     * The entity is stored at {@code <dataDir>/csv/<EntitySimpleName>.csv}.
     *
     * @param entityClass entity class
     * @param <T>         entity type
     * @return CSV data provider
     */
    public <T> IDataProvider<T> createCsvDataProvider(Class<T> entityClass) {
        log.debug("createCsvDataProvider[0]: entity={}", entityClass == null ? null : entityClass.getSimpleName());
        return DataProviderFactory.createCsv(entityClass, dataDirectory);
    }

    /**
     * Creates an XML data provider for the given domain entity class.
     * The entity is stored at {@code <dataDir>/xml/<EntitySimpleName>.xml}.
     *
     * @param entityClass entity class
     * @param <T>         entity type
     * @return XML data provider
     */
    public <T> IDataProvider<T> createXmlDataProvider(Class<T> entityClass) {
        log.debug("createXmlDataProvider[0]: entity={}", entityClass == null ? null : entityClass.getSimpleName());
        return DataProviderFactory.createXml(entityClass, dataDirectory);
    }

    /**
     * Creates a JDBC data provider configured from the loaded environment configuration.
     *
     * @param entityClass entity class
     * @param <T>         entity type
     * @return JDBC data provider
     */
    public <T> JdbcDataProvider<T> createJdbcDataProvider(Class<T> entityClass) {
        log.debug("createJdbcDataProvider[0]: entity={}",
                entityClass == null ? null : entityClass.getSimpleName());
        return DataProviderFactory.createJdbc(entityClass, configManager);
    }

    /**
     * Returns the JDBC database settings loaded from the environment configuration.
     *
     * @return database configuration
     */
    public DatabaseConfig getDatabaseConfig() {
        return DatabaseConfig.fromConfig(configManager);
    }

    /**
     * Loads a file through the file utilities, wrapping missing/invalid files into
     * {@link ru.sfedu.autosport.exception.DataProviderException}.
     *
     * @param fileName path to the file
     * @return file content
     */
    public String uploadFile(String fileName) {
        log.debug("uploadFile[0]: client loading file={}", fileName);
        return FileUtils.uploadFile(fileName);
    }

    /**
     * Reads a configuration value with a fallback.
     *
     * @param key          parameter name
     * @param defaultValue fallback value
     * @return configured or fallback value
     */
    public String getConfigValue(String key, String defaultValue) {
        log.debug("getConfigValue[0]: key={}", key);
        return configManager.getString(key, defaultValue);
    }

    /**
     * Reads a required configuration value.
     *
     * @param key parameter name
     * @return configured value
     * @throws ru.sfedu.autosport.exception.ConfigurationException if the key is missing
     */
    public String getRequiredConfigValue(String key) {
        log.debug("getRequiredConfigValue[0]: key={}", key);
        return configManager.getRequiredString(key);
    }

    /**
     * Reads a comma-separated configuration parameter as a list.
     *
     * @param key parameter name
     * @return configured list
     */
    public List<String> getConfigList(String key) {
        log.debug("getConfigList[0]: key={}", key);
        return configManager.getList(key);
    }

    /**
     * Reads integer-keyed configuration parameters under the given prefix.
     *
     * @param prefix key prefix, for example {@code months.}
     * @return ordered map of integer key to value
     */
    public Map<Integer, String> getConfigIntMap(String prefix) {
        log.debug("getConfigIntMap[0]: prefix={}", prefix);
        return configManager.getIntKeyMap(prefix);
    }

    /**
     * Writes information about the runtime environment to the configured appenders.
     */
    public void logBasicSystemInfo() {
        log.info("Launching the application...");
        log.info("Operating System: {} {}", System.getProperty("os.name"), System.getProperty("os.version"));
        log.info("JRE: {}", System.getProperty("java.version"));
        log.info("Java Launched From: {}", System.getProperty("java.home"));
        log.info("Class Path: {}", System.getProperty("java.class.path"));
        log.info("Library Path: {}", System.getProperty("java.library.path"));
        log.info("User Home Directory: {}", System.getProperty("user.home"));
        log.info("User Working Directory: {}", System.getProperty("user.dir"));
        log.info("Test INFO logging.");
    }

    /**
     * Filters a collection using a predicate.
     *
     * @param source    source collection
     * @param predicate filtering predicate
     * @param <T>       element type
     * @return filtered list
     */
    public <T> List<T> filterCollection(Collection<T> source, Predicate<T> predicate) {
        log.debug("filterCollection[0]: filtering {} elements", source == null ? 0 : source.size());
        return CollectionUtils.filter(source, predicate);
    }

    /**
     * Maps a collection using a function.
     *
     * @param source source collection
     * @param mapper mapping function
     * @param <T>    source element type
     * @param <R>    result element type
     * @return mapped list
     */
    public <T, R> List<R> mapCollection(Collection<T> source, Function<T, R> mapper) {
        log.debug("mapCollection[0]: mapping collection");
        return CollectionUtils.map(source, mapper);
    }

    /**
     * Sorts a collection using natural ordering.
     *
     * @param source source collection
     * @param <T>    comparable element type
     * @return sorted list
     */
    public <T extends Comparable<? super T>> List<T> sortCollection(Collection<T> source) {
        log.debug("sortCollection[0]: sorting collection");
        return CollectionUtils.sort(source);
    }

    /**
     * Sorts a collection using an explicit comparator.
     *
     * @param source     source collection
     * @param comparator comparator
     * @param <T>        element type
     * @return sorted list
     */
    public <T> List<T> sortCollection(Collection<T> source, Comparator<? super T> comparator) {
        log.debug("sortCollection[0]: sorting collection with comparator");
        return CollectionUtils.sort(source, comparator);
    }

    /**
     * Groups a collection by a string key.
     *
     * @param source    source collection
     * @param classifier grouping function
     * @param <T>       element type
     * @return grouped elements
     */
    public <T> Map<String, List<T>> groupCollection(Collection<T> source, Function<T, String> classifier) {
        log.debug("groupCollection[0]: grouping collection");
        return CollectionUtils.groupBy(source, classifier);
    }

    /**
     * Sums a double property of collection elements.
     *
     * @param source    source collection
     * @param extractor value extractor
     * @param <T>       element type
     * @return calculated sum
     */
    public <T> double sumCollection(Collection<T> source, ToDoubleFunction<T> extractor) {
        log.debug("sumCollection[0]: summing collection");
        return CollectionUtils.sum(source, extractor);
    }

    /**
     * Finds the first collection element matching a predicate.
     *
     * @param source    source collection
     * @param predicate matching predicate
     * @param <T>       element type
     * @return first matching element, if present
     */
    public <T> Optional<T> findFirst(Collection<T> source, Predicate<T> predicate) {
        log.debug("findFirst[0]: searching collection");
        return CollectionUtils.findFirst(source, predicate);
    }

    /**
     * Converts a collection to an ordered map.
     *
     * @param source       source collection
     * @param keyExtractor key extractor
     * @param <K>          key type
     * @param <V>          element type
     * @return map of elements by key
     */
    public <K, V> Map<K, V> toMap(Collection<V> source, Function<V, K> keyExtractor) {
        log.debug("toMap[0]: converting collection to map");
        return CollectionUtils.toMap(source, keyExtractor);
    }
}
