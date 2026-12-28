package ru.sfedu.autosport.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import java.net.InetSocketAddress;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.sfedu.autosport.Constants;
import ru.sfedu.autosport.exception.EntityNotFoundException;
import ru.sfedu.autosport.exception.ValidationException;
import ru.sfedu.autosport.history.HistoryContent;
import ru.sfedu.autosport.history.HistoryStatus;
import ru.sfedu.autosport.history.MongoHistoryRepository;
import ru.sfedu.autosport.history.TestHistoryRepositories.FailingHistoryRepository;
import ru.sfedu.autosport.model.team.Engineer;
import ru.sfedu.autosport.model.team.Team;

class AutosportServiceHistoryTest {

    private MongoServer server;
    private MongoHistoryRepository repository;
    private AutosportService service;

    @BeforeEach
    void setUp() {
        server = new MongoServer(new MemoryBackend());
        InetSocketAddress address = server.bind();
        String uri = "mongodb://" + address.getHostString() + ":" + address.getPort();
        repository = new MongoHistoryRepository(uri, "autosport_service_history_test", "history", 2000);
        service = new AutosportService(repository);
    }

    @AfterEach
    void tearDown() {
        repository.close();
        server.shutdownNow();
    }

    @Test
    void writesSuccessAndFaultRecordsForBusinessOperations() {
        assertTrue(service.isHistoryEnabled());
        Team team = service.createTeam(team("Alpha Racing"));

        List<HistoryContent> all = repository.findAll();
        assertEquals(1, all.size());
        HistoryContent created = all.get(0);
        assertEquals("Team", created.getClassName());
        assertEquals("createTeam", created.getMethodName());
        assertEquals(Constants.DEFAULT_ACTOR, created.getActor());
        assertEquals(HistoryStatus.SUCCESS, created.getStatus());
        assertNotNull(created.getCreatedDate());
        assertEquals(team.getId().longValue(), ((Number) created.getObject().get("id")).longValue());
        assertEquals("Alpha Racing", created.getObject().get("name"));

        Engineer engineer = new Engineer();
        engineer.setFirstName("Ivan");
        engineer.setLastName("Petrov");
        engineer.setMiddleName("Sergeevich");
        engineer.setBirthDate(LocalDate.of(1990, 1, 15));
        engineer.setNationality("RU");
        engineer.setPhone("+7-900-100-01-01");
        engineer.setEmail("ivan.petrov@example.com");
        engineer.setHireDate(LocalDate.of(2020, 2, 1));
        engineer.setExperienceYears(6);
        engineer.setSalary(120000.0);
        engineer.setCertificationLevel("FIA Grade A");
        Engineer registered = service.registerTeamMember(team.getId(), engineer);

        List<HistoryContent> memberHistory = repository.findByMethodName("registerTeamMember");
        assertEquals(1, memberHistory.size());
        assertEquals("Engineer", memberHistory.get(0).getClassName());
        assertEquals(registered.getId().longValue(),
                ((Number) memberHistory.get(0).getObject().get("id")).longValue());

        Engineer duplicate = new Engineer();
        duplicate.setFirstName("Ivan");
        duplicate.setLastName("Petrov");
        duplicate.setMiddleName("Sergeevich");
        duplicate.setBirthDate(LocalDate.of(1990, 1, 15));
        duplicate.setNationality("RU");
        duplicate.setPhone("+7-900-100-01-01");
        duplicate.setEmail("ivan.petrov@example.com");
        duplicate.setHireDate(LocalDate.of(2020, 2, 1));
        duplicate.setExperienceYears(6);
        duplicate.setSalary(120000.0);
        duplicate.setCertificationLevel("FIA Grade A");
        assertThrows(ValidationException.class, () -> service.registerTeamMember(team.getId(), duplicate));

        List<HistoryContent> faults = repository.findByStatus(HistoryStatus.FAULT);
        assertEquals(1, faults.size());
        assertEquals("registerTeamMember", faults.get(0).getMethodName());
        assertEquals("Engineer", faults.get(0).getClassName());
        assertEquals("ivan.petrov@example.com", faults.get(0).getObject().get("email"));

        assertThrows(EntityNotFoundException.class, () -> service.removeTeamMember(9999L));
        assertEquals(2, repository.findByStatus(HistoryStatus.FAULT).size());
        assertEquals(1, repository.findByClassNameAndObjectId("Engineer", registered.getId()).size());
        assertEquals(1, repository.findByClassName("Team").size());
        assertEquals(4, repository.findByActor(Constants.DEFAULT_ACTOR).size());
        assertEquals(4, repository.count());

        assertTrue(repository.findLatest(1).get(0).getMethodName().equals("removeTeamMember"));
        assertFalse(repository.findByDateRange(all.get(0).getCreatedDate().minusSeconds(1),
                all.get(0).getCreatedDate().plusSeconds(1)).isEmpty());
    }

    @Test
    void historyFailureIsLoggedAndDoesNotBreakBusinessOperations() {
        FailingHistoryRepository failing = new FailingHistoryRepository();
        AutosportService resilient = new AutosportService(failing);

        assertTrue(resilient.isHistoryEnabled());
        Team team = resilient.createTeam(team("Bravo Racing"));
        assertNotNull(team.getId());
        assertFalse(resilient.isHistoryEnabled());

        Team second = resilient.createTeam(team("Charlie Racing"));
        assertNotNull(second.getId());
        assertFalse(resilient.isHistoryEnabled());
        assertEquals(2, resilient.getAllTeams().size());
        assertEquals(1, failing.getSaveCalls());
    }

    @Test
    void serviceWithoutRepositoryDoesNotRecordHistory() {
        AutosportService plain = new AutosportService();
        assertFalse(plain.isHistoryEnabled());
        assertTrue(plain.getHistoryService().isEmpty());
        Team team = plain.createTeam(team("Delta Racing"));
        assertNotNull(team.getId());
    }

    private Team team(String name) {
        Team team = new Team();
        team.setName(name);
        team.setBaseLocation("Rostov-on-Don");
        team.setFoundedYear(2010);
        team.setChampionshipCategory("Touring");
        team.setBaseCurrency("RUB");
        team.setSeasonBudgetLimit(1_000_000.0);
        return team;
    }
}
