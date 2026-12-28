package ru.sfedu.autosport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AutosportClientTest {

    @Test
    void clientDelegatesGenericCollectionOperations() {
        AutosportClient client = new AutosportClient();
        List<Integer> numbers = Arrays.asList(4, 1, 7, 2);

        assertEquals(List.of(4, 2), client.filterCollection(numbers, n -> n % 2 == 0));
        assertEquals(List.of("4", "1", "7", "2"), client.mapCollection(numbers, String::valueOf));
        assertEquals(List.of(1, 2, 4, 7), client.sortCollection(numbers));
        assertEquals(14.0, client.sumCollection(numbers, Integer::doubleValue), 0.0001);
        assertEquals(List.of(7, 4), client.sortCollection(numbers, java.util.Comparator.reverseOrder()).subList(0, 2));

        Map<String, List<Integer>> grouped = client.groupCollection(numbers, n -> n % 2 == 0 ? "even" : "odd");
        assertEquals(List.of(4, 2), grouped.get("even"));
        assertEquals(List.of(1, 7), grouped.get("odd"));

        Optional<Integer> first = client.findFirst(numbers, n -> n > 3);
        assertTrue(first.isPresent());
        assertEquals(4, first.get());

        Map<Integer, String> byValue = client.toMap(List.of("1", "2"), Integer::valueOf);
        assertEquals("1", byValue.get(1));
    }

    @Test
    void startupInformationLoggingDoesNotThrow() {
        AutosportClient client = new AutosportClient();
        client.logBasicSystemInfo();
        assertTrue(true);
    }

    @Test
    void clientExposesEnvironmentCollectionsForAllFormats() {
        List<String> planets = List.of("Земля", "Сатурн", "Марс", "Венера");
        for (String path : List.of(
                "src/test/resources/config/environment.properties",
                "src/test/resources/config/environment.yml",
                "src/test/resources/config/environment.xml")) {
            AutosportClient client = new AutosportClient(path);
            assertEquals(planets, client.getConfigList("planets"));
            assertEquals(12, client.getConfigIntMap("months.").size());
            assertEquals("Январь", client.getConfigIntMap("months.").get(1));
            assertEquals("Autosport", client.getRequiredConfigValue("app.name"));
        }
    }

    @Test
    void defaultClientReadsRootEnvironmentProperties() {
        AutosportClient client = new AutosportClient();
        assertEquals("RUB", client.getConfigValue("app.currency", "USD"));
        assertEquals("Autosport", client.getConfigValue("app.name", ""));
    }
}
