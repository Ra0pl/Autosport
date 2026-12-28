package ru.sfedu.autosport.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.sfedu.autosport.Constants;
import ru.sfedu.autosport.config.ConfigManager;
import ru.sfedu.autosport.exception.HistoryException;
import ru.sfedu.autosport.exception.ValidationException;

class MongoHistoryRepositoryTest {

    private MongoServer server;
    private String uri;
    private MongoHistoryRepository repository;

    @BeforeEach
    void setUp() {
        server = new MongoServer(new MemoryBackend());
        InetSocketAddress address = server.bind();
        uri = "mongodb://" + address.getHostString() + ":" + address.getPort();
        repository = new MongoHistoryRepository(uri, "autosport_test", "history_test", 2000);
    }

    @AfterEach
    void tearDown() {
        if (repository != null) {
            repository.close();
        }
        if (server != null) {
            server.shutdownNow();
        }
    }

    @Test
    void savesAndFindsHistoryContentEntityBean() {
        HistoryContent content = record("Team", "createTeam", "system", HistoryStatus.SUCCESS,
                LocalDateTime.of(2026, 4, 1, 10, 15, 30, 123_000_000));
        content.setObject(nestedObject(42L));

        HistoryContent saved = repository.save(content);

        assertEquals(content.getId(), saved.getId());
        assertEquals(1L, repository.count());
        Optional<HistoryContent> loaded = repository.findById(content.getId());
        assertTrue(loaded.isPresent());
        assertEquals(content, loaded.get());
        assertEquals(HistoryStatus.SUCCESS, loaded.get().getStatus());
        assertEquals("Team", loaded.get().getClassName());
        assertEquals("createTeam", loaded.get().getMethodName());
        assertEquals("system", loaded.get().getActor());
        assertEquals(LocalDateTime.of(2026, 4, 1, 10, 15, 30, 123_000_000), loaded.get().getCreatedDate());
        assertEquals(42, ((Number) loaded.get().getObject().get("id")).intValue());
        assertEquals("Alpha Racing", loaded.get().getObject().get("name"));
        assertEquals(List.of("engineer", "driver"), loaded.get().getObject().get("roles"));
        @SuppressWarnings("unchecked")
        Map<String, Object> details = (Map<String, Object>) loaded.get().getObject().get("details");
        assertEquals(7, ((Number) details.get("rank")).intValue());
    }

    @Test
    void saveGeneratesDefaultsForMissingFieldsAndValidatesRequiredOnes() {
        HistoryContent minimal = new HistoryContent();
        minimal.setClassName("Driver");
        minimal.setMethodName("registerTeamMember");
        minimal.setStatus(HistoryStatus.FAULT);

        HistoryContent saved = repository.save(minimal);

        assertNotNull(saved.getId());
        UUID.fromString(saved.getId());
        assertEquals(Constants.DEFAULT_ACTOR, saved.getActor());
        assertNotNull(saved.getCreatedDate());
        assertEquals(0, saved.getCreatedDate().getNano() % 1_000_000);
        assertTrue(saved.getObject().isEmpty());
        assertEquals(saved, repository.findById(saved.getId()).orElseThrow());

        assertThrows(ValidationException.class, () -> repository.save(null));
        assertThrows(ValidationException.class, () -> repository.save(new HistoryContent()));
        HistoryContent missingMethod = record("Team", "createTeam", "system", HistoryStatus.SUCCESS,
                LocalDateTime.now());
        missingMethod.setMethodName(" ");
        assertThrows(ValidationException.class, () -> repository.save(missingMethod));
        HistoryContent missingStatus = record("Team", "createTeam", "system", null, LocalDateTime.now());
        assertThrows(ValidationException.class, () -> repository.save(missingStatus));
        assertEquals(1L, repository.count());
    }

    @Test
    void duplicateIdentifierIsReportedAsHistoryException() {
        HistoryContent content = record("Team", "createTeam", "system", HistoryStatus.SUCCESS,
                LocalDateTime.now());
        repository.save(content);

        assertThrows(HistoryException.class, () -> repository.save(content));
        assertEquals(1L, repository.count());
    }

    @Test
    void queriesFilterOrderAndLimitRecords() {
        LocalDateTime base = LocalDateTime.of(2026, 4, 2, 9, 0, 0);
        HistoryContent first = repository.save(record("Team", "createTeam", "system", HistoryStatus.SUCCESS,
                base, 1L));
        HistoryContent second = repository.save(record("Driver", "registerTeamMember", "admin",
                HistoryStatus.FAULT, base.plusMinutes(10), 1L));
        HistoryContent third = repository.save(record("Team", "updateTeamMember", "admin",
                HistoryStatus.SUCCESS, base.plusMinutes(20), 1L));
        HistoryContent fourth = repository.save(record("Car", "addCar", "system", HistoryStatus.SUCCESS,
                base.plusMinutes(30), 2L));

        assertEquals(4L, repository.count());
        assertEquals(List.of(first, second, third, fourth), repository.findAll());
        assertEquals(List.of(fourth, third), repository.findLatest(2));
        assertEquals(List.of(first, third), repository.findByClassName("Team"));
        assertEquals(List.of(first, second, third), repository.findByObjectId(1L));
        assertEquals(List.of(first, third), repository.findByClassNameAndObjectId("Team", 1L));
        assertEquals(List.of(second), repository.findByMethodName("registerTeamMember"));
        assertEquals(List.of(second), repository.findByStatus(HistoryStatus.FAULT));
        assertEquals(3, repository.findByStatus(HistoryStatus.SUCCESS).size());
        assertEquals(List.of(second, third), repository.findByActor("admin"));
        assertEquals(List.of(second, third),
                repository.findByDateRange(base.plusMinutes(10), base.plusMinutes(20)));
        assertEquals(List.of(first, second, third),
                repository.findByDateRange(null, base.plusMinutes(20)));
        assertEquals(List.of(third, fourth), repository.findByDateRange(base.plusMinutes(15), null));
        assertEquals(4, repository.findByDateRange(null, null).size());
        assertTrue(repository.findByClassName("Unknown").isEmpty());
        assertTrue(repository.findByObjectId(999L).isEmpty());
        assertEquals(Optional.empty(), repository.findById("missing"));
        assertTrue(repository.findLatest(100).size() == 4);

        assertTrue(repository.deleteById(second.getId()));
        assertFalse(repository.deleteById(second.getId()));
        assertEquals(3L, repository.count());

        repository.deleteAll();
        assertEquals(0L, repository.count());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void invalidQueryArgumentsAreRejected() {
        assertThrows(ValidationException.class, () -> repository.findById(" "));
        assertThrows(ValidationException.class, () -> repository.findLatest(0));
        assertThrows(ValidationException.class, () -> repository.findByClassName(null));
        assertThrows(ValidationException.class, () -> repository.findByMethodName(""));
        assertThrows(ValidationException.class, () -> repository.findByStatus(null));
        assertThrows(ValidationException.class, () -> repository.findByActor(" "));
        assertThrows(ValidationException.class, () -> repository.findByClassNameAndObjectId("", 1L));
        LocalDateTime now = LocalDateTime.now();
        assertThrows(ValidationException.class, () -> repository.findByDateRange(now, now.minusSeconds(1)));
        assertThrows(ValidationException.class, () -> repository.deleteById(null));
    }

    @Test
    void closedRepositoryRejectsOperations() {
        repository.close();
        repository.close();

        assertThrows(HistoryException.class, repository::count);
        assertThrows(HistoryException.class, () -> repository.save(record("Team", "createTeam", "system",
                HistoryStatus.SUCCESS, LocalDateTime.now())));
    }

    @Test
    void validatesConstructorArgumentsAndSupportsConfigManager(@TempDir Path tempDir) throws Exception {
        assertThrows(ValidationException.class, () -> new MongoHistoryRepository(null, "db"));
        assertThrows(ValidationException.class, () -> new MongoHistoryRepository(" ", "db"));
        assertThrows(ValidationException.class, () -> new MongoHistoryRepository(uri, " "));
        assertThrows(ValidationException.class, () -> new MongoHistoryRepository(uri, "db", "history", 0));
        try (MongoHistoryRepository unreachable =
                     new MongoHistoryRepository("mongodb://127.0.0.1:1", "db", "history", 200)) {
            assertThrows(HistoryException.class, unreachable::count);
        }

        Path configFile = tempDir.resolve("environment.properties");
        Files.writeString(configFile, String.join(System.lineSeparator(),
                "mongo.uri=" + uri,
                "mongo.database=autosport_config_test",
                "mongo.collection=config_history"));
        ConfigManager config = ConfigManager.load(configFile.toString());

        try (MongoHistoryRepository configured = new MongoHistoryRepository(config)) {
            assertTrue(configured.toString().contains("autosport_config_test"));
            assertTrue(configured.toString().contains("config_history"));
            configured.save(record("Team", "createTeam", "system", HistoryStatus.SUCCESS, LocalDateTime.now()));
            assertEquals(1L, configured.count());
        }
    }

    private HistoryContent record(String className, String methodName, String actor, HistoryStatus status,
                                  LocalDateTime createdDate) {
        return record(className, methodName, actor, status, createdDate, 1L);
    }

    private HistoryContent record(String className, String methodName, String actor, HistoryStatus status,
                                  LocalDateTime createdDate, long objectId) {
        HistoryContent content = new HistoryContent();
        content.setId(UUID.randomUUID().toString());
        content.setClassName(className);
        content.setCreatedDate(createdDate.truncatedTo(ChronoUnit.MILLIS));
        content.setActor(actor);
        content.setMethodName(methodName);
        content.setObject(new LinkedHashMap<>(Map.of("id", objectId, "name", className + "-" + methodName)));
        content.setStatus(status);
        return content;
    }

    private Map<String, Object> nestedObject(long id) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("rank", 7);
        details.put("active", true);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("name", "Alpha Racing");
        result.put("roles", new ArrayList<>(List.of("engineer", "driver")));
        result.put("details", details);
        return result;
    }
}
