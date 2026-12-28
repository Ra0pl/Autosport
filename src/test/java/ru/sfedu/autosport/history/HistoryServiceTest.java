package ru.sfedu.autosport.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import ru.sfedu.autosport.Constants;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.model.team.Team;

class HistoryServiceTest {

    @Test
    void recordsEntityStateWithDefaultActorAndStatuses() {
        InMemoryHistoryRepository repository = new InMemoryHistoryRepository();
        HistoryService service = new HistoryService(repository);

        Team team = new Team(5L, "Alpha Racing", "Rostov-on-Don", 2010, "Touring", "RUB",
                1_000_000.0, 250_000.0);
        HistoryContent success = service.recordSuccess("createTeam", team);
        HistoryContent fault = service.recordFault("createTeam", null);

        assertEquals(2, repository.saved.size());
        assertEquals(HistoryStatus.SUCCESS, success.getStatus());
        assertEquals("Team", success.getClassName());
        assertEquals("createTeam", success.getMethodName());
        assertEquals(Constants.DEFAULT_ACTOR, success.getActor());
        assertEquals(Constants.DEFAULT_ACTOR, service.getActor());
        assertNotNull(success.getCreatedDate());
        assertNotNull(success.getId());
        assertEquals("Alpha Racing", success.getObject().get("name"));
        assertEquals(5, ((Number) success.getObject().get("id")).intValue());

        assertEquals(HistoryStatus.FAULT, fault.getStatus());
        assertEquals("Unknown", fault.getClassName());
        assertTrue(fault.getObject().isEmpty());
        assertEquals(repository, service.getRepository());
    }

    @Test
    void customActorIsNormalizedAndBlankDefaultsToSystem() {
        InMemoryHistoryRepository repository = new InMemoryHistoryRepository();

        HistoryService custom = new HistoryService(repository, "  dispatcher  ");
        HistoryService blank = new HistoryService(repository, "   ");
        HistoryContent customRecord = custom.record("updateTeamMember", new Team(), HistoryStatus.SUCCESS);
        HistoryContent blankRecord = blank.record("updateTeamMember", new Team(), HistoryStatus.FAULT);

        assertEquals("dispatcher", custom.getActor());
        assertEquals("dispatcher", customRecord.getActor());
        assertEquals(Constants.DEFAULT_ACTOR, blank.getActor());
        assertEquals(Constants.DEFAULT_ACTOR, blankRecord.getActor());
    }

    @Test
    void recordRejectsInvalidArguments() {
        InMemoryHistoryRepository repository = new InMemoryHistoryRepository();
        HistoryService service = new HistoryService(repository);

        assertThrows(ValidationException.class, () -> new HistoryService(null));
        assertThrows(ValidationException.class, () -> service.record(" ", new Team(), HistoryStatus.SUCCESS));
        assertThrows(ValidationException.class, () -> service.record(null, new Team(), HistoryStatus.SUCCESS));
        assertThrows(ValidationException.class, () -> service.record("createTeam", new Team(), null));
        assertTrue(repository.saved.isEmpty());
    }

    @Test
    void recordStoresStateOfRequestedObjectType() {
        InMemoryHistoryRepository repository = new InMemoryHistoryRepository();
        HistoryService service = new HistoryService(repository, "tester");
        Team team = new Team();
        team.setId(1L);
        team.setName("Nested Team");

        HistoryContent content = service.record("createTeam", team, HistoryStatus.SUCCESS);

        assertEquals("Team", content.getClassName());
        assertEquals("Nested Team", content.getObject().get("name"));
        assertEquals(1, ((Number) content.getObject().get("id")).intValue());
        assertEquals("tester", content.getActor());
    }

    private static class InMemoryHistoryRepository implements HistoryRepository {

        private final List<HistoryContent> saved = new ArrayList<>();

        @Override
        public HistoryContent save(HistoryContent content) {
            saved.add(content);
            return content;
        }

        @Override
        public Optional<HistoryContent> findById(String id) {
            return saved.stream().filter(item -> id.equals(item.getId())).findFirst();
        }

        @Override
        public List<HistoryContent> findAll() {
            return List.copyOf(saved);
        }

        @Override
        public List<HistoryContent> findLatest(int limit) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<HistoryContent> findByClassName(String className) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<HistoryContent> findByObjectId(long objectId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<HistoryContent> findByClassNameAndObjectId(String className, long objectId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<HistoryContent> findByMethodName(String methodName) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<HistoryContent> findByStatus(HistoryStatus status) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<HistoryContent> findByActor(String actor) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<HistoryContent> findByDateRange(LocalDateTime from, LocalDateTime to) {
            throw new UnsupportedOperationException();
        }

        @Override
        public long count() {
            return saved.size();
        }

        @Override
        public boolean deleteById(String id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void deleteAll() {
            saved.clear();
        }
    }
}
