package ru.sfedu.autosport.utils;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Generic collection operations based on the Java Stream API and lambda expressions.
 * All methods validate arguments and log their execution.
 */
public final class CollectionUtils {

    private static final Logger log = LogManager.getLogger(CollectionUtils.class);

    private CollectionUtils() {
    }

    /**
     * Filters a collection by the given predicate.
     *
     * @param source    source collection, must not be {@code null}
     * @param predicate filtering predicate, must not be {@code null}
     * @param <T>       element type
     * @return new list containing matching elements in the original order
     * @throws IllegalArgumentException if source or predicate is {@code null}
     */
    public static <T> List<T> filter(Collection<T> source, Predicate<T> predicate) {
        log.debug("filter[0]: filtering collection, predicate={}", predicate);
        try {
            requireNotNull(source, "source");
            requireNotNull(predicate, "predicate");
            List<T> result = source.stream()
                    .filter(predicate)
                    .collect(Collectors.toList());
            log.debug("filter[1]: selected {} of {} elements", result.size(), source.size());
            return result;
        } catch (RuntimeException ex) {
            log.error("filter[2]: failed to filter collection: {}", ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Applies a mapping function to every collection element.
     *
     * @param source  source collection, must not be {@code null}
     * @param mapper  mapping function, must not be {@code null}
     * @param <T>     source element type
     * @param <R>     result element type
     * @return new list of mapped elements
     * @throws IllegalArgumentException if source or mapper is {@code null}
     */
    public static <T, R> List<R> map(Collection<T> source, Function<T, R> mapper) {
        log.debug("map[0]: mapping collection, mapper={}", mapper);
        try {
            requireNotNull(source, "source");
            requireNotNull(mapper, "mapper");
            List<R> result = source.stream()
                    .map(mapper)
                    .collect(Collectors.toList());
            log.debug("map[1]: mapped {} elements", result.size());
            return result;
        } catch (RuntimeException ex) {
            log.error("map[2]: failed to map collection: {}", ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Sorts a collection using the natural ordering of its elements.
     *
     * @param source source collection, must not be {@code null}
     * @param <T>    comparable element type
     * @return new sorted list
     * @throws IllegalArgumentException if source is {@code null}
     */
    public static <T extends Comparable<? super T>> List<T> sort(Collection<T> source) {
        log.debug("sort[0]: sorting collection using natural order");
        try {
            requireNotNull(source, "source");
            List<T> result = source.stream()
                    .sorted()
                    .collect(Collectors.toList());
            log.debug("sort[1]: sorted {} elements", result.size());
            return result;
        } catch (RuntimeException ex) {
            log.error("sort[2]: failed to sort collection: {}", ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Sorts a collection using an explicit comparator.
     *
     * @param source     source collection, must not be {@code null}
     * @param comparator comparator, must not be {@code null}
     * @param <T>        element type
     * @return new sorted list
     * @throws IllegalArgumentException if source or comparator is {@code null}
     */
    public static <T> List<T> sort(Collection<T> source, Comparator<? super T> comparator) {
        log.debug("sort[0]: sorting collection using comparator={}", comparator);
        try {
            requireNotNull(source, "source");
            requireNotNull(comparator, "comparator");
            List<T> result = source.stream()
                    .sorted(comparator)
                    .collect(Collectors.toList());
            log.debug("sort[1]: sorted {} elements", result.size());
            return result;
        } catch (RuntimeException ex) {
            log.error("sort[2]: failed to sort collection with comparator: {}", ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Groups collection elements by a string key.
     *
     * @param source    source collection, must not be {@code null}
     * @param classifier grouping function, must not be {@code null}
     * @param <T>       element type
     * @return map of key to list of grouped elements
     * @throws IllegalArgumentException if source or classifier is {@code null}
     */
    public static <T> Map<String, List<T>> groupBy(Collection<T> source, Function<T, String> classifier) {
        log.debug("groupBy[0]: grouping collection, classifier={}", classifier);
        try {
            requireNotNull(source, "source");
            requireNotNull(classifier, "classifier");
            Map<String, List<T>> result = source.stream()
                    .collect(Collectors.groupingBy(classifier, LinkedHashMap::new, Collectors.toList()));
            log.debug("groupBy[1]: produced {} groups", result.size());
            return result;
        } catch (RuntimeException ex) {
            log.error("groupBy[2]: failed to group collection: {}", ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Sums a double-valued property of collection elements.
     *
     * @param source     source collection, must not be {@code null}
     * @param extractor  value extractor, must not be {@code null}
     * @param <T>        element type
     * @return sum of extracted values, or {@code 0.0} for an empty collection
     * @throws IllegalArgumentException if source or extractor is {@code null}
     */
    public static <T> double sum(Collection<T> source, ToDoubleFunction<T> extractor) {
        log.debug("sum[0]: summing collection values");
        try {
            requireNotNull(source, "source");
            requireNotNull(extractor, "extractor");
            double result = source.stream()
                    .mapToDouble(extractor)
                    .sum();
            log.debug("sum[1]: calculated sum={}", result);
            return result;
        } catch (RuntimeException ex) {
            log.error("sum[2]: failed to sum collection: {}", ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Finds the first element matching the predicate.
     *
     * @param source    source collection, must not be {@code null}
     * @param predicate matching predicate, must not be {@code null}
     * @param <T>       element type
     * @return optional first matching element
     * @throws IllegalArgumentException if source or predicate is {@code null}
     */
    public static <T> Optional<T> findFirst(Collection<T> source, Predicate<T> predicate) {
        log.debug("findFirst[0]: searching collection");
        try {
            requireNotNull(source, "source");
            requireNotNull(predicate, "predicate");
            Optional<T> result = source.stream()
                    .filter(predicate)
                    .findFirst();
            log.debug("findFirst[1]: element found={}", result.isPresent());
            return result;
        } catch (RuntimeException ex) {
            log.error("findFirst[2]: failed to search collection: {}", ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Converts a collection to a map using a key extractor.
     *
     * @param source      source collection, must not be {@code null}
     * @param keyExtractor key extractor, must not be {@code null}
     * @param <K>         key type
     * @param <V>         element type
     * @return ordered map of extracted key to element
     * @throws IllegalArgumentException if source or keyExtractor is {@code null}, or a key is duplicated
     */
    public static <K, V> Map<K, V> toMap(Collection<V> source, Function<V, K> keyExtractor) {
        log.debug("toMap[0]: converting collection to map");
        try {
            requireNotNull(source, "source");
            requireNotNull(keyExtractor, "keyExtractor");
            Map<K, V> result = source.stream()
                    .collect(Collectors.toMap(
                            keyExtractor,
                            value -> value,
                            (first, second) -> {
                                throw new IllegalArgumentException("Duplicate key while converting collection to map");
                            },
                            LinkedHashMap::new));
            log.debug("toMap[1]: converted {} elements", result.size());
            return result;
        } catch (RuntimeException ex) {
            log.error("toMap[2]: failed to convert collection to map: {}", ex.getMessage(), ex);
            throw ex;
        }
    }

    /**
     * Validates that a value is not {@code null}.
     *
     * @param value value to check
     * @param name  parameter name for the error message
     * @param <T>   value type
     * @return the same value
     * @throws IllegalArgumentException if value is {@code null}
     */
    public static <T> T requireNotNull(T value, String name) {
        if (value == null) {
            log.error("requireNotNull[0]: parameter '{}' must not be null", name);
            throw new IllegalArgumentException("Parameter '" + name + "' must not be null");
        }
        return value;
    }
}
