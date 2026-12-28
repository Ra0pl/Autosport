package ru.sfedu.autosport;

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
import ru.sfedu.autosport.utils.CollectionUtils;

/**
 * Public API entry point of the Autosport library.
 * The client wires together logging, environment configuration and business logic.
 */
public class AutosportClient {

    private static final Logger log = LogManager.getLogger(AutosportClient.class);

    /**
     * Creates the client and logs application startup information.
     */
    public AutosportClient() {
        log.debug("AutosportClient[0]: starting application.........");
        logBasicSystemInfo();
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
