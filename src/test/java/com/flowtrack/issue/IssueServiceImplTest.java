package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.HistoryEntry;
import com.flowtrack.api.HistoryField;
import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Role;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.api.TransitionRefusedException;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.testutil.FakeWorkflowEngine;
import com.flowtrack.testutil.TestDb;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Real database (TestDb) and the fake engine. The fake's states 1, 2, 3 are the first states TestDb creates.
class IssueServiceImplTest {

    private TestDb t;
    private FakeWorkflowEngine engine;
    private IssueServiceImpl service;
    private final List<String> heard = new ArrayList<>();
    private long project;
    private User dev;
    private User reporter;
    private User admin;

    @BeforeEach
    void setUp() {
        t = TestDb.fresh();
        long wf = t.workflow("Scrum", "To Do", "In Progress", "Done");
        dev = user("amine", Role.DEVELOPER);
        reporter = user("sara", Role.REPORTER);
        admin = user("admin", Role.ADMIN);
        project = t.project("FT", wf, admin.id());
        engine = FakeWorkflowEngine.withStates("To Do", "In Progress", "Done");
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        service = new IssueServiceImpl(t.database(), new JdbcIssueRepository(), new JdbcProjectRepository(),
                new JdbcHistoryRepository(), engine, new IssueValidator(), clock);
        service.addListener(i -> heard.add(i.getKey()));
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    private User user(String name, Role role) {
        return new User(t.user(name, role), name, name, Set.of(role), true);
    }

    private Issue create(String title, User by) {
        return service.create(new NewIssueRequest(project, IssueType.BUG, title, "", Priority.HIGH, null, null, null,
                Set.of("ui")), by);
    }

    private List<HistoryEntry> history(long issueId) {
        return t.database().withConnection(c -> new JdbcHistoryRepository().findByIssue(c, issueId));
    }

    @Test
    void createGivesKeysInOrderInitialStateAndACreatedRow() {
        Issue first = create("Login fails", dev);
        Issue second = create("Crash", dev);
        assertEquals("FT-1", first.getKey());
        assertEquals("FT-2", second.getKey());
        assertEquals(1, first.getStateId());
        assertEquals(dev.id(), first.getReporterId());
        assertEquals(List.of(HistoryField.CREATED), history(first.getId()).stream().map(HistoryEntry::field).toList());
        assertEquals(List.of("FT-1", "FT-2"), heard);
    }

    @Test
    void createValidatesTheRequest() {
        assertThrows(ValidationException.class, () -> create(" ", dev));
        assertEquals(0, t.count("issues"));
    }

    @Test
    void updateRecordsOneRowPerChangedField() {
        Issue i = create("Login", dev);
        i.setTitle("Login fails");
        i.setPriority(Priority.LOW);
        i.setLabels(Set.of("ui", "auth"));
        service.update(i, dev);
        List<HistoryEntry> rows = history(i.getId());
        assertEquals(List.of(HistoryField.CREATED, HistoryField.TITLE, HistoryField.PRIORITY, HistoryField.LABELS),
                rows.stream().map(HistoryEntry::field).toList());
        assertEquals("4", rows.get(2).oldValue());
        assertEquals("auth,ui", rows.get(3).newValue());
    }

    @Test
    void updateWithoutChangeWritesNothing() {
        Issue i = create("Login", dev);
        service.update(i, dev);
        assertEquals(1, history(i.getId()).size());
    }

    @Test
    void reporterEditsOwnIssueButNotSomeoneElses() {
        Issue own = create("Mine", reporter);
        own.setTitle("Mine, edited");
        service.update(own, reporter);
        Issue other = create("Theirs", dev);
        other.setTitle("Hacked");
        assertThrows(PermissionDeniedException.class, () -> service.update(other, reporter));
    }

    @Test
    void updateCannotChangeTheStateOrTheSprint() {
        Issue i = create("Login", dev);
        i.setStateId(2);
        assertThrows(IllegalArgumentException.class, () -> service.update(i, dev));
    }

    @Test
    void allowedMoveChangesTheStateAndRecordsIt() {
        Issue i = create("Login", dev);
        Issue moved = service.moveTo(i.getId(), 2, dev);
        assertEquals(2, moved.getStateId());
        HistoryEntry last = history(i.getId()).get(1);
        assertEquals(HistoryField.STATE, last.field());
        assertEquals("1", last.oldValue());
        assertEquals("2", last.newValue());
    }

    @Test
    void refusedMoveThrowsAllReasonsAndChangesNothing() {
        Issue i = create("Login", dev);
        heard.clear();
        engine.refuseMovesTo(3, "Only a Reviewer can do this (you are Developer)", "Needs 1 approved review (has 0)");
        TransitionRefusedException e = assertThrows(TransitionRefusedException.class, () -> service.moveTo(i.getId(), 3, dev));
        assertEquals(2, e.reasons().size());
        assertEquals(1, service.findById(i.getId()).orElseThrow().getStateId());
        assertEquals(1, history(i.getId()).size());
        assertTrue(heard.isEmpty());
    }

    @Test
    void doneSetsResolvedAtAndLeavingClearsIt() {
        Issue i = create("Login", dev);
        assertNotNull(service.moveTo(i.getId(), 3, dev).getResolvedAt());
        assertNull(service.moveTo(i.getId(), 1, dev).getResolvedAt());
    }

    @Test
    void assignToSprintRecordsTheSprint() {
        long sprint = t.sprint(project, "Sprint 1", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 12), SprintStatus.PLANNED);
        Issue i = create("Login", dev);
        service.assignToSprint(i.getId(), sprint, dev);
        assertEquals(1, service.findBySprint(sprint).size());
        assertTrue(service.findBacklog(project).isEmpty());
        HistoryEntry row = history(i.getId()).get(1);
        assertEquals(HistoryField.SPRINT, row.field());
        assertEquals(String.valueOf(sprint), row.newValue());
        assertThrows(PermissionDeniedException.class, () -> service.assignToSprint(i.getId(), null, reporter));
    }

    @Test
    void onlyAnAdminDeletes() {
        Issue i = create("Login", dev);
        assertThrows(PermissionDeniedException.class, () -> service.delete(i.getId(), dev));
        service.delete(i.getId(), admin);
        assertTrue(service.findById(i.getId()).isEmpty());
        assertEquals(0, t.count("issue_history"));
    }

    @Test
    void listenersAreCalledOncePerChange() {
        Issue i = create("Login", dev);
        service.moveTo(i.getId(), 2, dev);
        assertEquals(List.of("FT-1", "FT-1"), heard);
    }
}
