package ru.sfedu.autosport.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ru.sfedu.autosport.exception.ConfigurationException;

class ConfigManagerTest {

    private static final List<String> CONFIG_PATHS = List.of(
            "src/test/resources/config/environment.properties",
            "src/test/resources/config/environment.yml",
            "src/test/resources/config/environment.xml");

    @Test
    void allFormatsProvideSamePlanetsList() {
        List<String> expected = List.of("Земля", "Сатурн", "Марс", "Венера");
        for (String path : CONFIG_PATHS) {
            ConfigManager manager = ConfigManager.load(path);
            assertEquals(expected, manager.getList("planets"), "Planets list mismatch for " + path);
        }
    }

    @Test
    void allFormatsProvideMonthsMap() {
        for (String path : CONFIG_PATHS) {
            ConfigManager manager = ConfigManager.load(path);
            Map<Integer, String> months = manager.getIntKeyMap("months.");
            assertEquals(12, months.size(), "Months count mismatch for " + path);
            assertEquals("Январь", months.get(1), "January mismatch for " + path);
            assertEquals("Июнь", months.get(6), "June mismatch for " + path);
            assertEquals("Декабрь", months.get(12), "December mismatch for " + path);
            assertEquals(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12),
                    List.copyOf(months.keySet()), "Months order mismatch for " + path);
        }
    }

    @Test
    void typedGettersReadValuesAndDefaults() {
        for (String path : CONFIG_PATHS) {
            ConfigManager manager = ConfigManager.load(path);
            assertEquals("Autosport", manager.getRequiredString("app.name"));
            assertEquals("RUB", manager.getString("app.currency", "USD"));
            assertEquals("USD", manager.getString("missing.key", "USD"));
            assertEquals(10_000_000.0, manager.getDouble("team.defaultBudgetLimit", 0.0), 0.001);
            assertEquals("Touring", manager.getString("team.defaultChampionshipCategory", ""));
            assertEquals(42, manager.getInt("missing.int", 42));
            assertEquals(43L, manager.getLong("missing.long", 43L));
            assertTrue(manager.getBoolean("missing.boolean", true));
            assertTrue(manager.getRequiredString("app.name").contains("Autosport"));
        }
    }

    @Test
    void rootEnvironmentFilesAreEquivalentInAllFormats() {
        ConfigManager properties = ConfigManager.load("environment.properties");
        ConfigManager yaml = ConfigManager.load("environment.yml");
        ConfigManager xml = ConfigManager.load("environment.xml");
        assertEquals(properties.asMap(), yaml.asMap(), "YAML and properties must contain the same parameters");
        assertEquals(properties.asMap(), xml.asMap(), "XML and properties must contain the same parameters");
        assertEquals("RUB", properties.getRequiredString("app.currency"));
        assertEquals("Autosport", yaml.getRequiredString("app.name"));
        assertEquals("autosport", xml.getRequiredString("mongo.database"));
    }

    @Test
    void defaultConfigurationCanBeOverriddenByJvmProperty() {
        String previous = System.getProperty("config.path");
        try {
            System.setProperty("config.path", "src/test/resources/config/environment.properties");
            assertEquals(List.of("Земля", "Сатурн", "Марс", "Венера"),
                    ConfigManager.loadDefault().getList("planets"));
            System.clearProperty("config.path");
            System.setProperty("config", "src/test/resources/config/environment.yml");
            assertEquals("Январь", ConfigManager.loadDefault().getIntKeyMap("months.").get(1));
        } finally {
            System.clearProperty("config.path");
            System.clearProperty("config");
            if (previous != null) {
                System.setProperty("config.path", previous);
            }
        }
    }

    @Test
    void missingFileRaisesConfigurationException() {
        assertThrows(ConfigurationException.class, () -> ConfigManager.load("no-such-config.properties"));
    }

    @Test
    void unsupportedFormatRaisesConfigurationException() {
        assertThrows(ConfigurationException.class, () -> ConfigFormat.fromPath("environment.txt"));
        assertThrows(ConfigurationException.class, () -> ConfigManager.load("environment.json"));
    }

    @Test
    void invalidTypedValueRaisesConfigurationException() {
        ConfigManager manager = ConfigManager.load("src/test/resources/config/environment.properties");
        assertThrows(ConfigurationException.class, () -> manager.getInt("app.name", 0));
        assertThrows(ConfigurationException.class, () -> manager.getDouble("app.name", 0.0));
        assertThrows(ConfigurationException.class, () -> manager.getBoolean("app.name", false));
        assertThrows(ConfigurationException.class, () -> manager.getRequiredString("missing.key"));
        assertThrows(ConfigurationException.class, () -> manager.getIntKeyMap(null));
    }
}
