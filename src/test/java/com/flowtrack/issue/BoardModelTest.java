package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Project;
import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.testutil.FakeWorkflowEngine;
import com.flowtrack.testutil.InMemoryIssueService;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BoardModelTest {

    private final User amine = new User(3, "amine", "Amine", Set.of(Role.DEVELOPER), true);
    private final Project ft = new Project(1, "FT", "FlowTrack", "", FakeWorkflowEngine.WORKFLOW_ID, 3, Instant.EPOCH);
    private FakeWorkflowEngine engine;
    private InMemoryIssueService issues;
    private BoardModel board;

    @BeforeEach
    void setUp() {
        engine = FakeWorkflowEngine.withStates("To Do", "In Progress", "Done");
        issues = new InMemoryIssueService("FT", 1);
        board = new BoardModel(engine, issues, ft);
        issues.addListener(board);
    }

    private Issue create(String title, Priority p) {
        return issues.create(new NewIssueRequest(1, IssueType.TASK, title, "", p, null, null, null, null), amine);
    }

    private List<String> titles(int column) {
        return board.columns().get(column).cards().stream().map(Issue::getTitle).toList();
    }

    @Test
    void oneColumnPerStateInOrder() {
        assertEquals(List.of("To Do", "In Progress", "Done"), board.columns().stream().map(c -> c.state().name()).toList());
    }

    @Test
    void cardsAreSortedByPriorityThenKey() {
        create("Low", Priority.LOW);
        create("High one", Priority.HIGH);
        create("High two", Priority.HIGH);
        assertEquals(List.of("High one", "High two", "Low"), titles(0));
    }

    @Test
    void changesRefreshTheBoardAndTellTheView() {
        AtomicInteger redraws = new AtomicInteger();
        board.addListener(redraws::incrementAndGet);
        Issue i = create("Login", Priority.MEDIUM);
        issues.moveTo(i.getId(), 2, amine);
        assertTrue(titles(0).isEmpty());
        assertEquals(List.of("Login"), titles(1));
        assertEquals(2, redraws.get());
    }

    @Test
    void issuesOfOtherProjectsAreIgnored() {
        AtomicInteger redraws = new AtomicInteger();
        board.addListener(redraws::incrementAndGet);
        issues.create(new NewIssueRequest(2, IssueType.TASK, "Other", "", null, null, null, null, null), amine);
        assertEquals(0, redraws.get());
        assertTrue(titles(0).isEmpty());
    }

    @Test
    void quickFilterKeepsOnlyMatchingCards() {
        Issue a = create("A", Priority.MEDIUM);
        create("B", Priority.MEDIUM);
        board.showOnly(Set.of(a.getId()));
        assertEquals(List.of("A"), titles(0));
        board.showOnly(null);
        assertEquals(2, titles(0).size());
    }

    @Test
    void canDropAsksTheEngine() {
        Issue i = create("Login", Priority.MEDIUM);
        engine.refuseMovesTo(3, "Needs 1 approved review (has 0)");
        assertFalse(board.canDrop(i, 3, amine).allowed());
        assertTrue(board.canDrop(i, 2, amine).allowed());
    }
}
