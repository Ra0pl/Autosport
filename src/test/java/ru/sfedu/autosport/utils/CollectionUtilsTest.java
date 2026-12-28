package ru.sfedu.autosport.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CollectionUtilsTest {

    @Test
    void filterReturnsMatchingElementsInOriginalOrder() {
        List<Integer> source = Arrays.asList(5, 2, 8, 1, 4);
        List<Integer> result = CollectionUtils.filter(source, n -> n % 2 == 0);
        assertEquals(List.of(2, 8, 4), result);
    }

    @Test
    void filterRejectsNullArguments() {
        assertThrows(IllegalArgumentException.class, () -> CollectionUtils.filter(null, n -> true));
        assertThrows(IllegalArgumentException.class, () -> CollectionUtils.filter(List.of(1, 2), null));
    }

    @Test
    void mapTransformsEveryElement() {
        List<String> words = List.of("java", "maven", "log4j");
        List<Integer> lengths = CollectionUtils.map(words, String::length);
        assertEquals(List.of(4, 5, 5), lengths);
    }

    @Test
    void sortSupportsNaturalOrderAndComparator() {
        List<Integer> numbers = List.of(3, 1, 2);
        assertEquals(List.of(1, 2, 3), CollectionUtils.sort(numbers));
        assertEquals(List.of(3, 2, 1), CollectionUtils.sort(numbers, Comparator.reverseOrder()));
    }

    @Test
    void groupByBuildsOrderedGroups() {
        List<String> names = List.of("Alex", "Anna", "Boris", "Bob");
        Map<String, List<String>> groups = CollectionUtils.groupBy(names, name -> name.substring(0, 1));
        assertEquals(List.of("Alex", "Anna"), groups.get("A"));
        assertEquals(List.of("Boris", "Bob"), groups.get("B"));
    }

    @Test
    void sumComputesTotalForExtractor() {
        List<String> words = List.of("one", "three", "ten");
        assertEquals(3 + 5 + 3, CollectionUtils.sum(words, String::length), 0.0001);
        assertEquals(0.0, CollectionUtils.sum(List.<String>of(), String::length), 0.0001);
    }

    @Test
    void findFirstReturnsOptional() {
        List<String> names = List.of("Alex", "Anna", "Boris");
        Optional<String> found = CollectionUtils.findFirst(names, name -> name.startsWith("B"));
        assertTrue(found.isPresent());
        assertEquals("Boris", found.get());
        assertFalse(CollectionUtils.findFirst(names, name -> name.startsWith("Z")).isPresent());
    }

    @Test
    void toMapRejectsDuplicateKeys() {
        List<String> values = List.of("aa", "ab", "ba");
        assertThrows(IllegalArgumentException.class,
                () -> CollectionUtils.toMap(values, value -> value.substring(0, 1)));
        Map<String, String> unique = CollectionUtils.toMap(List.of("aa", "ba"), value -> value.substring(0, 1));
        assertEquals("aa", unique.get("a"));
        assertEquals("ba", unique.get("b"));
    }

    @Test
    void requireNotNullReturnsValueAndThrowsForNull() {
        assertEquals("value", CollectionUtils.requireNotNull("value", "test"));
        assertThrows(IllegalArgumentException.class, () -> CollectionUtils.requireNotNull(null, "test"));
    }
}
