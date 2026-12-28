package ru.sfedu.autosport.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.sfedu.autosport.AutosportClient;
import ru.sfedu.autosport.Main;
import ru.sfedu.autosport.model.fleet.Car;
import ru.sfedu.autosport.model.team.Team;

/**
 * Integration tests for client data providers and CLI provider commands.
 */
class ProviderCliTest {

    @TempDir
    private Path tempDir;

    @Test
    void clientExposesDataDirectoryAndProviders() throws Exception {
        Path config = tempDir.resolve("environment.properties");
        Files.writeString(config,
                "db.platform=h2\n"
                        + "db.url=jdbc:h2:mem:cli_client;DB_CLOSE_DELAY=-1\n"
                        + "db.user=sa\n"
                        + "db.password=\n"
                        + "data.dir=" + tempDir.resolve("data").toString().replace("\\", "/") + "\n",
                StandardCharsets.UTF_8);

        try (AutosportClient client = new AutosportClient(config.toString())) {
            assertEquals(tempDir.resolve("data").toAbsolutePath().normalize(), client.getDataDirectory());
            assertEquals(DatabasePlatform.H2, client.getDatabaseConfig().getPlatform());
            assertTrue(client.createDataProvider(DataProviderType.CSV, Team.class) instanceof DataProviderCsv);
            assertTrue(client.createDataProvider(DataProviderType.XML, Team.class) instanceof DataProviderXml);
            assertTrue(client.createJdbcDataProvider(Car.class) instanceof JdbcDataProvider);
        }
    }

    @Test
    void cliProviderCommandsRunCrudAgainstCsvXmlAndJdbc() throws Exception {
        Path dataDir = tempDir.resolve("data");
        Path config = tempDir.resolve("environment.properties");
        Files.writeString(config,
                "db.platform=h2\n"
                        + "db.url=jdbc:h2:mem:cli_cmd_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1\n"
                        + "db.user=sa\n"
                        + "db.password=\n"
                        + "data.dir=" + dataDir.toString().replace("\\", "/") + "\n",
                StandardCharsets.UTF_8);

        String previousConfig = System.getProperty("config.path");
        System.setProperty("config.path", config.toString());
        try {
            String teamJson = "{\"name\":\"CLI Team\",\"baseLocation\":\"Rostov\",\"foundedYear\":2010}";
            Main.main(new String[]{"csv", "save", "Team", teamJson});
            Main.main(new String[]{"csv", "list", "Team"});
            Main.main(new String[]{"csv", "update", "Team",
                    "{\"id\":1,\"name\":\"CLI Team Updated\",\"foundedYear\":2011}"});
            Main.main(new String[]{"csv", "get", "Team", "1"});
            Main.main(new String[]{"xml", "save", "Team", teamJson});
            Main.main(new String[]{"xml", "list", "Team"});
            Main.main(new String[]{"jdbc", "save", "Car",
                    "{\"chassisNumber\":\"CLI-001\",\"model\":\"F1\",\"status\":\"READY\"}"});
            Main.main(new String[]{"jdbc", "list", "Car"});
            Main.main(new String[]{"jdbc", "delete", "Car", "1"});
            Main.main(new String[]{"h2", "init", "Race"});
            Main.main(new String[]{"mysql", "path", "Team"});
            Main.main(new String[]{"csv", "path", "Team"});
            Main.main(new String[]{"csv", "delete", "Team", "1"});
            Main.main(new String[]{"csv", "deleteall", "Team"});
            Main.main(new String[]{"files"});
            Main.main(new String[]{"csv"});
            Main.main(new String[]{"csv", "unknown", "Team"});
            Main.main(new String[]{"csv", "get", "Team", "not-a-number"});
            Main.main(new String[]{"csv", "save", "UnknownEntity", "{}"});

            IDataProvider<Team> csvProvider = new AutosportClient(config.toString())
                    .createCsvDataProvider(Team.class);
            assertTrue(Files.exists(csvProvider.getDataSourcePath()));
            assertTrue(Files.exists(dataDir.resolve("csv").resolve("Team.csv")));
            assertTrue(Files.exists(dataDir.resolve("xml").resolve("Team.xml")));
            assertFalse(csvProvider.getAllRecords().stream()
                    .anyMatch(t -> "CLI Team Updated".equals(t.getName())));
        } finally {
            if (previousConfig == null) {
                System.clearProperty("config.path");
            } else {
                System.setProperty("config.path", previousConfig);
            }
        }
    }
}
