package com.flowtrack.sprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.Role;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.testutil.InMemoryIssueService;
import com.flowtrack.testutil.TestDb;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SprintServiceImplTest {

    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);
    private TestDb t;
    private InMemoryIssueService issues;
    private SprintServiceImpl service;
    private long project;
    private final User dev = new User(3, "amine", "Amine", Set.of(Role.DEVELOPER), true);

    @BeforeEach
    void setUp() {
        t = TestDb.fresh();
        long lead = t.user("yahya", Role.ADMIN);
        project = t.project("FT", t.workflow("Scrum", "To Do", "Done"), lead);
        issues = new InMemoryIssueService();
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T09:00:00Z"), ZoneOffset.UTC);
        service = new SprintServiceImpl(t.database(), new JdbcSprintRepository(), issues, new SprintValidator(), clock);
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    private Sprint create(String name, LocalDate start) {
        return service.create(project, name, "goal", start, start.plusDays(9), 30, dev);
    }

    private Issue issue(Integer points, boolean resolved) {
        return issues.add(Issue.builder().projectId(project).title("t").storyPoints(points)
                .resolvedAt(resolved ? Instant.parse("2026-12-05T10:00:00Z") : null).build());
    }

    @Test
    void createValidatesAndNeedsPlanSprint() {
        Sprint s = create("Sprint 1", DEC_1);
        assertEquals(SprintStatus.PLANNED, s.status());
        assertThrows(ValidationException.class, () -> create("Sprint 1", DEC_1.plusDays(20)));
        User reporter = new User(9, "sara", "Sara", Set.of(Role.REPORTER), true);
        assertThrows(PermissionDeniedException.class, () -> service.create(project, "S", "", DEC_1, DEC_1, 0, reporter));
    }

    @Test
    void startCommitsThePointsOfItsIssues() {
        Sprint s = create("Sprint 1", DEC_1);
        service.addIssue(s.id(), issue(5, false).getId(), dev);
        service.addIssue(s.id(), issue(3, false).getId(), dev);
        service.addIssue(s.id(), issue(null, false).getId(), dev);
        Sprint started = service.start(s.id(), dev);
        assertEquals(Integer.valueOf(8), started.committedPoints());
        assertEquals(started, service.activeSprint(project).orElseThrow());
    }

    @Test
    void onlyOneActiveSprintPerProject() {
        Sprint one = create("Sprint 1", DEC_1);
        Sprint two = create("Sprint 2", DEC_1.plusDays(14));
        service.start(one.id(), dev);
        ValidationException e = assertThrows(ValidationException.class, () -> service.start(two.id(), dev));
        assertEquals("Close 'Sprint 1' before starting another sprint", e.getMessage());
    }

    @Test
    void closeSendsUnfinishedIssuesBackToTheBacklog() {
        Sprint s = create("Sprint 1", DEC_1);
        Issue done = issue(5, true);
        Issue open = issue(3, false);
        service.addIssue(s.id(), done.getId(), dev);
        service.addIssue(s.id(), open.getId(), dev);
        service.start(s.id(), dev);
        assertEquals(SprintStatus.CLOSED, service.close(s.id(), dev).status());
        assertEquals(List.of(done.getId()), issues.findBySprint(s.id()).stream().map(Issue::getId).toList());
        assertNull(issues.findById(open.getId()).orElseThrow().getSprintId());
    }

    @Test
    void closedSprintTakesNoIssueAndOnlyPlannedCanBeEdited() {
        Sprint s = create("Sprint 1", DEC_1);
        Sprint renamed = service.edit(new Sprint(s.id(), project, "Sprint One", "", DEC_1, DEC_1.plusDays(4), 10, null,
                SprintStatus.PLANNED), dev);
        assertEquals("Sprint One", service.findById(s.id()).orElseThrow().name());
        service.start(s.id(), dev);
        assertThrows(ValidationException.class, () -> service.edit(renamed, dev));
        service.close(s.id(), dev);
        assertThrows(ValidationException.class, () -> service.addIssue(s.id(), issue(1, false).getId(), dev));
        assertTrue(service.activeSprint(project).isEmpty());
    }
}
