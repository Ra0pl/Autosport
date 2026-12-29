package ru.sfedu.autosport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.sfedu.autosport.model.team.Team;
import ru.sfedu.autosport.provider.jdbc.AutosportDatabase;

/**
 * Tests the interactive console menu with scripted input against a temporary H2 database.
 */
@Tag("crud")
class ConsoleMenuTest {

    @Test
    void menuRunsFullTeamCrudAgainstTemporaryDatabase(@TempDir Path tempDir) throws Exception {
        String jdbcUrl = "jdbc:h2:file:"
                + tempDir.resolve("menu-h2db").toAbsolutePath().toString().replace('\\', '/');
        Path configFile = tempDir.resolve("environment.properties");
        Files.writeString(configFile, String.join(System.lineSeparator(),
                "app.name=Autosport",
                "app.currency=RUB",
                "app.language=en",
                "team.defaultBudgetLimit=5000000",
                "team.defaultChampionshipCategory=Touring",
                "db.url=" + jdbcUrl,
                "db.user=sa",
                "db.password=",
                "mongo.uri=mongodb://localhost:27017",
                "mongo.database=autosport_menu_test",
                "mongo.collection=history",
                "data.dir=" + tempDir.resolve("data").toAbsolutePath().toString().replace('\\', '/')));

        String input = String.join("\n",
                "1",
                "3",
                "Menu Team", "Moscow", "2015", "", "", "5000000",
                "4",
                "1", "Menu Team Updated", "", "2016", "", "", "6000000",
                "1",
                "2", "1",
                "5", "1", "YES",
                "0",
                "0");

        InputStream originalIn = System.in;
        try (AutosportClient client = new AutosportClient(configFile.toString())) {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            new ConsoleMenu(client).run();

            assertTrue(client.getService().getAllTeams().isEmpty());
            AutosportDatabase database = client.getDatabase().orElseThrow();
            assertTrue(database.getTeamProvider().getAllRecords().isEmpty());
        } finally {
            System.setIn(originalIn);
        }
    }

    @Test
    void menuUpdatesAndReadsTeamBeforeDeleting(@TempDir Path tempDir) throws Exception {
        String jdbcUrl = "jdbc:h2:file:"
                + tempDir.resolve("menu-h2db2").toAbsolutePath().toString().replace('\\', '/');
        Path configFile = tempDir.resolve("environment.properties");
        Files.writeString(configFile, String.join(System.lineSeparator(),
                "app.name=Autosport",
                "app.currency=RUB",
                "app.language=en",
                "team.defaultBudgetLimit=5000000",
                "team.defaultChampionshipCategory=Touring",
                "db.url=" + jdbcUrl,
                "db.user=sa",
                "db.password=",
                "mongo.uri=mongodb://localhost:27017",
                "mongo.database=autosport_menu_test2",
                "mongo.collection=history",
                "data.dir=" + tempDir.resolve("data").toAbsolutePath().toString().replace('\\', '/')));

        String input = String.join("\n",
                "1",
                "3",
                "Menu Team", "Moscow", "2015", "", "", "5000000",
                "4",
                "1", "Menu Team Updated", "", "2016", "", "", "6000000",
                "0",
                "0");

        InputStream originalIn = System.in;
        try (AutosportClient client = new AutosportClient(configFile.toString())) {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            new ConsoleMenu(client).run();

            Team team = client.getService().getAllTeams().get(0);
            assertEquals("Menu Team Updated", team.getName());
            assertEquals(2016, team.getFoundedYear());
            assertEquals(6_000_000.0, team.getSeasonBudgetLimit());
        } finally {
            System.setIn(originalIn);
        }
    }

    @Test
    void menuHandlesInvalidInputMissingEntitiesAndFailedActions(@TempDir Path tempDir) throws Exception {
        String jdbcUrl = "jdbc:h2:file:"
                + tempDir.resolve("menu-errors-h2db").toAbsolutePath().toString().replace('\\', '/');
        Path configFile = tempDir.resolve("environment.properties");
        Files.writeString(configFile, String.join(System.lineSeparator(),
                "app.name=Autosport",
                "app.currency=RUB",
                "app.language=en",
                "team.defaultBudgetLimit=5000000",
                "team.defaultChampionshipCategory=Touring",
                "db.url=" + jdbcUrl,
                "db.user=sa",
                "db.password=",
                "mongo.uri=mongodb://localhost:27017",
                "mongo.database=autosport_menu_error_test",
                "mongo.collection=history",
                "data.dir=" + tempDir.resolve("data").toAbsolutePath().toString().replace('\\', '/')));

        String input = String.join("\n",
                "99",
                "1",
                "2", "abc", "999",
                "4", "999",
                "5", "999", "YES",
                "3",
                "Menu Error Team", "Moscow", "bad-year", "2015", "", "", "bad-budget", "5000000",
                "5", "1", "YES",
                "0",
                "0");

        InputStream originalIn = System.in;
        try (AutosportClient client = new AutosportClient(configFile.toString())) {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            new ConsoleMenu(client).run();

            assertTrue(client.getService().getAllTeams().isEmpty());
            AutosportDatabase database = client.getDatabase().orElseThrow();
            assertTrue(database.getTeamProvider().getAllRecords().isEmpty());
        } finally {
            System.setIn(originalIn);
        }
    }
}
