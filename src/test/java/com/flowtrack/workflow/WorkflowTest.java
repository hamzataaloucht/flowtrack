package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Role;
import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.Transition;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WorkflowTest {

    private Workflow scrum;

    // To Do -> In Progress -> Done, and In Progress -> To Do
    @BeforeEach
    void setUp() {
        scrum = new Workflow(1, "Scrum", "", true);
        scrum.addState(new State(12, 1, "Done", StateCategory.DONE, 2));
        scrum.addState(new State(10, 1, "To Do", StateCategory.TODO, 0));
        scrum.addState(new State(11, 1, "In Progress", StateCategory.IN_PROGRESS, 1));
        scrum.setInitialStateId(10);
        scrum.addTransition(new Transition(20, 1, 10, 11, "Start"));
        scrum.addTransition(new Transition(21, 1, 11, 12, "Finish"));
        scrum.addTransition(new Transition(22, 1, 11, 10, "Stop"));
        scrum.setGuards(21, List.of(new RequiredFieldGuard(IssueField.STORY_POINTS)));
    }

    @Test
    void statesAreOrderedByPosition() {
        assertEquals(List.of("To Do", "In Progress", "Done"), scrum.states().stream().map(State::name).toList());
        assertEquals("To Do", scrum.initialState().orElseThrow().name());
    }

    @Test
    void transitionsFromReturnsOnlyOutgoingOnes() {
        assertEquals(List.of(21L, 22L), scrum.transitionsFrom(11).stream().map(Transition::id).toList());
        assertTrue(scrum.transitionsFrom(12).isEmpty());
    }

    @Test
    void transitionBetween() {
        assertEquals("Finish", scrum.transitionBetween(11, 12).orElseThrow().name());
        assertTrue(scrum.transitionBetween(10, 12).isEmpty());
    }

    @Test
    void stateLookups() {
        assertEquals("Done", scrum.state(12).orElseThrow().name());
        assertEquals(11, scrum.stateNamed("in progress").orElseThrow().id());
        assertTrue(scrum.state(99).isEmpty());
    }

    @Test
    void guardsOfATransition() {
        assertEquals(1, scrum.guardsOf(21).size());
        assertTrue(scrum.guardsOf(20).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> scrum.setGuards(99, List.of()));
    }

    @Test
    void removeStateAlsoRemovesItsTransitionsAndGuards() {
        scrum.removeState(11);
        assertEquals(2, scrum.states().size());
        assertTrue(scrum.transitions().isEmpty());
        assertTrue(scrum.guardsOf(21).isEmpty());
    }

    @Test
    void removingTheInitialStateClearsIt() {
        scrum.removeState(10);
        assertEquals(0, scrum.getInitialStateId());
        assertTrue(scrum.initialState().isEmpty());
    }

    @Test
    void duplicateIdsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> scrum.addState(new State(10, 1, "Again", StateCategory.TODO, 3)));
        assertThrows(IllegalArgumentException.class, () -> scrum.addTransition(new Transition(20, 1, 12, 10, "Reopen")));
    }

    @Test
    void copyIsDeep() {
        Workflow copy = scrum.copy();
        copy.setName("My Scrum");
        copy.removeState(12);
        copy.setGuards(20, List.of(new RequiredRoleGuard(Role.DEVELOPER)));
        assertEquals("Scrum", scrum.getName());
        assertEquals(3, scrum.states().size());
        assertEquals(1, scrum.guardsOf(21).size());
        assertTrue(scrum.guardsOf(20).isEmpty());
        assertEquals(2, copy.states().size());
    }

    @Test
    void summaryForLists() {
        assertEquals("Scrum (built-in)", scrum.summary().toString());
        assertFalse(new Workflow(2, "Mine", null, false).summary().isDefault());
    }
}
