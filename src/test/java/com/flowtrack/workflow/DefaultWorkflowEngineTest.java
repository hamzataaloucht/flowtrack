package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.Role;
import com.flowtrack.api.State;
import com.flowtrack.api.Transition;
import com.flowtrack.api.User;
import com.flowtrack.testutil.InMemoryReviewRepository;
import com.flowtrack.testutil.InMemoryWorkflowRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DefaultWorkflowEngineTest {

    private static final User AMINE = new User(3, "amine", "Amine", Set.of(Role.DEVELOPER), true);
    private static final User HOUSSAM = new User(4, "houssam", "Houssam", Set.of(Role.REVIEWER), true);

    private final InMemoryWorkflowRepository workflows = new InMemoryWorkflowRepository();
    private final InMemoryReviewRepository reviews = new InMemoryReviewRepository();
    private DefaultWorkflowEngine engine;
    private Workflow scrum;
    private long todo;
    private long progress;
    private long review;
    private long done;

    @BeforeEach
    void setUp() {
        scrum = workflows.save(DefaultWorkflows.scrum());
        Map<Long, String> names = Map.of(3L, "amine", 4L, "houssam");
        engine = new DefaultWorkflowEngine(workflows, reviews, names::get);
        todo = id("To Do");
        progress = id("In Progress");
        review = id("In Review");
        done = id("Done");
    }

    private long id(String state) {
        return scrum.stateNamed(state).orElseThrow().id();
    }

    private Issue issueIn(long stateId) {
        return Issue.builder().id(7).key("FT-7").stateId(stateId).build();
    }

    @Test
    void allowedWhenEveryGuardPasses() {
        Issue i = issueIn(todo);
        i.setAssigneeId(3L);
        assertTrue(engine.check(i, progress, AMINE).allowed());
    }

    @Test
    void refusedSameStateWithTheExactMessage() {
        assertEquals(List.of("Issue is already in 'In Review'"), engine.check(issueIn(review), review, AMINE).reasons());
    }

    @Test
    void refusedStateOfAnotherWorkflow() {
        Workflow bugs = workflows.save(DefaultWorkflows.bugTracking());
        long open = bugs.stateNamed("Open").orElseThrow().id();
        assertEquals(List.of("State " + open + " is not part of workflow 'Scrum'"), engine.check(issueIn(todo), open, AMINE).reasons());
    }

    @Test
    void refusedWithoutTransition() {
        assertEquals(List.of("No transition from 'To Do' to 'Done'"), engine.check(issueIn(todo), done, AMINE).reasons());
    }

    @Test
    void refusedMissingField() {
        assertEquals(List.of("Field 'Assignee' must be filled"), engine.check(issueIn(todo), progress, AMINE).reasons());
    }

    @Test
    void twoFailingGuardsGiveTwoReasonsInOrder() {
        assertEquals(List.of("Only a Reviewer can do this (you are Developer)", "Needs 1 approved review (has 0)"),
                engine.check(issueIn(review), done, AMINE).reasons());
    }

    @Test
    void reviewerWithAnApprovalMayClose() {
        reviews.insert(new Review(0, 7, 4, ReviewDecision.APPROVED, "ok", Instant.parse("2026-12-01T10:00:00Z")));
        assertTrue(engine.check(issueIn(review), done, HOUSSAM).allowed());
    }

    @Test
    void availableTransitionsOnlyThoseWhoseGuardsPass() {
        Issue i = issueIn(progress);
        List<String> names = engine.availableTransitions(i, AMINE).stream().map(Transition::name).toList();
        assertEquals(List.of("Stop"), names);
        i.setStoryPoints(3);
        assertEquals(2, engine.availableTransitions(i, AMINE).size());
    }

    @Test
    void statesAreOrderedByPositionAndInitialStateIsKnown() {
        assertEquals(List.of("To Do", "In Progress", "In Review", "Done"),
                engine.states(scrum.getId()).stream().map(State::name).toList());
        assertEquals(todo, engine.initialState(scrum.getId()).id());
        assertEquals("Done", engine.state(done).name());
    }

    @Test
    void unknownStateOrWorkflowIsNotFound() {
        assertThrows(NotFoundException.class, () -> engine.state(999));
        assertThrows(NotFoundException.class, () -> engine.states(999));
        assertThrows(NotFoundException.class, () -> engine.check(issueIn(999), todo, AMINE));
    }
}
