package com.flowtrack.sprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Role;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.testutil.FakeSession;
import com.flowtrack.testutil.InMemoryIssueService;
import com.flowtrack.testutil.TestDb;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SprintPlanningModelTest {

    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);

    private TestDb t;
    private InMemoryIssueService issues;
    private SprintPlanningModel model;
    private FakeSession session;
    private long project;

    @BeforeEach
    void setUp() {
        t = TestDb.fresh();
        long lead = t.user("yahya", Role.ADMIN);
        project = t.project("FT", t.workflow("Scrum", "To Do", "Done"), lead);
        issues = new InMemoryIssueService();
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T09:00:00Z"), ZoneOffset.UTC);
        SprintServiceImpl sprints = new SprintServiceImpl(t.database(), new JdbcSprintRepository(), issues,
                new SprintValidator(), clock);
        session = FakeSession.as(lead, "yahya", Role.DEVELOPER);
        model = new SprintPlanningModel(sprints, issues, session);
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    private Issue issue(Integer points) {
        return issues.add(Issue.builder().projectId(project).title("t").priority(Priority.MEDIUM).storyPoints(points)
                .build());
    }

    private Sprint sprint(String name, LocalDate start, String capacity) {
        assertEquals(Optional.empty(), model.create(project, name, "", start, start.plusDays(9), capacity));
        return model.openSprints(project).stream().filter(s -> s.name().equals(name)).findFirst().orElseThrow();
    }

    @Test
    void create_suggestsTheNextName_andValidates() {
        assertEquals("Sprint 1", model.suggestName(project));
        sprint("Sprint 1", DEC_1, "20");
        assertEquals("Sprint 2", model.suggestName(project));
        assertEquals(Optional.of("A sprint named 'Sprint 1' already exists"),
                model.create(project, "Sprint 1", "", DEC_1.plusDays(20), DEC_1.plusDays(25), ""));
        assertEquals(Optional.of("Capacity must be a number"),
                model.create(project, "S", "", DEC_1, DEC_1.plusDays(1), "lots"));
        assertEquals(Optional.of("Choose the start and end dates"), model.create(project, "S", "", null, DEC_1, "1"));
    }

    @Test
    void addingIssues_movesThemOutOfTheBacklog_andCountsTheLoad() {
        Sprint s = sprint("Sprint 1", DEC_1, "10");
        Issue a = issue(5);
        Issue b = issue(8);
        issue(null);
        assertEquals(3, model.backlog(project).size());

        assertEquals(Optional.empty(), model.add(s.id(), a.getId()));
        assertEquals("5 / 10 pts", model.capacityText(s));
        assertFalse(model.overCapacity(s));

        assertEquals(Optional.empty(), model.add(s.id(), b.getId()));
        assertEquals("13 / 10 pts", model.capacityText(s));
        assertTrue(model.overCapacity(s));
        assertEquals(1, model.backlog(project).size());
        assertEquals(2, model.issuesOf(s.id()).size());

        assertEquals(Optional.empty(), model.remove(b.getId()));
        assertEquals(5, model.load(s.id()));
    }

    @Test
    void sprintWithoutCapacity_isNeverOver() {
        Sprint s = sprint("Free", DEC_1, " ");
        model.add(s.id(), issue(40).getId());
        assertEquals("40 pts", model.capacityText(s));
        assertFalse(model.overCapacity(s));
    }

    @Test
    void startAndClose_activeSprintComesFirst() {
        Sprint first = sprint("Sprint 1", DEC_1, "10");
        Sprint second = sprint("Sprint 2", DEC_1.plusDays(10), "10");
        assertEquals(Optional.empty(), model.start(second.id()));
        List<Sprint> open = model.openSprints(project);
        assertEquals(SprintStatus.ACTIVE, open.get(0).status());
        assertEquals(second.id(), open.get(0).id());

        assertEquals(Optional.of("Close 'Sprint 2' before starting another sprint"), model.start(first.id()));
        assertEquals(Optional.empty(), model.close(second.id()));
        assertEquals(List.of(first.id()), model.openSprints(project).stream().map(Sprint::id).toList());
    }

    @Test
    void closedSprint_refusesNewIssues() {
        Sprint s = sprint("Sprint 1", DEC_1, "10");
        model.start(s.id());
        model.close(s.id());
        assertEquals(Optional.of("'Sprint 1' is closed"), model.add(s.id(), issue(1).getId()));
    }

    @Test
    void withoutThePermission_theMessageIsShown() {
        Sprint s = sprint("Sprint 1", DEC_1, "10");
        session.login(new com.flowtrack.api.User(50, "sara", "Sara", java.util.Set.of(Role.REPORTER), true));
        assertTrue(model.start(s.id()).orElseThrow().contains("Sara"));
    }
}
