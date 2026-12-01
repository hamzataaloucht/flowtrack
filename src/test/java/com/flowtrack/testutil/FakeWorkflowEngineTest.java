package com.flowtrack.testutil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.Role;
import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.Transition;
import com.flowtrack.api.User;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FakeWorkflowEngineTest {

    private final FakeWorkflowEngine engine = FakeWorkflowEngine.withStates("To Do", "In Progress", "Done");
    private final User amine = new User(3, "amine", "Amine", Set.of(Role.DEVELOPER), true);

    private Issue issueIn(long stateId) {
        return Issue.builder().id(1).stateId(stateId).build();
    }

    @Test
    void statesHaveIdsPositionsAndCategories() {
        List<State> states = engine.states(FakeWorkflowEngine.WORKFLOW_ID);
        assertEquals(3, states.size());
        assertEquals(StateCategory.TODO, states.get(0).category());
        assertEquals(StateCategory.IN_PROGRESS, states.get(1).category());
        assertEquals(StateCategory.DONE, states.get(2).category());
        assertEquals(1, engine.initialState(1).id());
        assertEquals(3, engine.stateId("Done"));
    }

    @Test
    void everyMoveIsAllowedByDefault() {
        assertTrue(engine.check(issueIn(1), 3, amine).allowed());
        assertEquals(1, engine.checkCount());
    }

    @Test
    void sameStateIsRefused() {
        assertEquals(List.of("Issue is already in 'To Do'"), engine.check(issueIn(1), 1, amine).reasons());
    }

    @Test
    void refuseMovesToOneState() {
        engine.refuseMovesTo(3, "Needs 1 approved review (has 0)", "Field 'Story points' must be filled");
        assertEquals(2, engine.check(issueIn(2), 3, amine).reasons().size());
        assertTrue(engine.check(issueIn(2), 1, amine).allowed());
        engine.allowAll();
        assertTrue(engine.check(issueIn(2), 3, amine).allowed());
    }

    @Test
    void refuseAll() {
        engine.refuseAll("Frozen");
        assertFalse(engine.check(issueIn(1), 2, amine).allowed());
        assertTrue(engine.availableTransitions(issueIn(1), amine).isEmpty());
    }

    @Test
    void availableTransitionsSkipCurrentAndRefusedStates() {
        engine.refuseMovesTo(3, "No");
        List<Transition> moves = engine.availableTransitions(issueIn(1), amine);
        assertEquals(1, moves.size());
        assertEquals(2, moves.get(0).toStateId());
    }

    @Test
    void unknownStateIsNotFound() {
        assertThrows(NotFoundException.class, () -> engine.state(42));
    }
}
