package ru.sfedu.autosport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.sfedu.autosport.history.HistoryContent;
import ru.sfedu.autosport.model.team.Team;

class AutosportClientHistoryTest {

    @Test
    void clientWiresMongoHistoryRepositoryFromConfiguration(@TempDir Path tempDir) throws Exception {
        MongoServer server = new MongoServer(new MemoryBackend());
        try {
            InetSocketAddress address = server.bind();
            Path configFile = tempDir.resolve("environment.properties");
            Files.writeString(configFile, String.join(System.lineSeparator(),
                    "app.name=AutosportTest",
                    "mongo.uri=mongodb://" + address.getHostString() + ":" + address.getPort(),
                    "mongo.database=autosport_client_test",
                    "mongo.collection=history"));

            try (AutosportClient client = new AutosportClient(configFile.toString())) {
                assertTrue(client.getHistoryRepository().isPresent());
                assertTrue(client.getService().isHistoryEnabled());

                Team team = new Team();
                team.setName("Client History Team");
                team.setBaseLocation("Rostov-on-Don");
                team.setFoundedYear(2010);
                team.setChampionshipCategory("Touring");
                team.setBaseCurrency("RUB");
                team.setSeasonBudgetLimit(1_000_000.0);
                client.getService().createTeam(team);

                var records = client.getHistoryRepository().orElseThrow().findByClassName("Team");
                assertEquals(1, records.size());
                HistoryContent record = records.get(0);
                assertNotNull(record.getId());
                assertEquals("createTeam", record.getMethodName());
                assertEquals("Client History Team", record.getObject().get("name"));
            }
        } finally {
            server.shutdownNow();
        }
    }
}
