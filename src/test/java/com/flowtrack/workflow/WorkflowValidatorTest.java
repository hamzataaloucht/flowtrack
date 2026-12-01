package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.Transition;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WorkflowValidatorTest {

    private final WorkflowValidator validator = new WorkflowValidator();
    private Workflow w;

    // To Do -> In Review -> Done, a valid starting point that each test breaks in one way.
    @BeforeEach
    void valid() {
        w = new Workflow(1, "Review flow", "", false);
        w.addState(new State(1, 1, "To Do", StateCategory.TODO, 0));
        w.addState(new State(2, 1, "In Review", StateCategory.IN_PROGRESS, 1));
        w.addState(new State(3, 1, "Done", StateCategory.DONE, 2));
        w.setInitialStateId(1);
        w.addTransition(new Transition(10, 1, 1, 2, "Submit"));
        w.addTransition(new Transition(11, 1, 2, 3, "Approve"));
    }

    private List<String> errors() {
        return validator.validate(w);
    }

    @Test
    void validWorkflowHasNoError() {
        assertTrue(errors().isEmpty());
    }

    @Test
    void v1Name() {
        w.setName("  ");
        assertEquals(List.of("Workflow name is required"), errors());
        w.setName("x".repeat(41));
        assertEquals(List.of("Workflow name is too long (max 40)"), errors());
    }

    @Test
    void v2AtLeastTwoStates() {
        Workflow one = new Workflow(2, "Tiny", "", false);
        one.addState(new State(1, 2, "Done", StateCategory.DONE, 0));
        one.setInitialStateId(1);
        assertTrue(validator.validate(one).contains("A workflow needs at least 2 states"));
    }

    @Test
    void v3DuplicateStateNameIgnoringCase() {
        w.addState(new State(4, 1, "done", StateCategory.DONE, 3));
        w.addTransition(new Transition(12, 1, 2, 4, "Close"));
        assertEquals(List.of("Duplicate state name 'done'"), errors());
    }

    @Test
    void v4InitialStateMustExistAndNotBeDone() {
        w.setInitialStateId(3);
        assertTrue(errors().contains("The initial state must not be a DONE state"));
        w.setInitialStateId(0);
        assertTrue(errors().contains("The workflow needs an initial state"));
    }

    @Test
    void v5NeedsADoneState() {
        w.removeState(3);
        w.addState(new State(3, 1, "Finished", StateCategory.IN_PROGRESS, 2));
        w.addTransition(new Transition(11, 1, 2, 3, "Approve"));
        w.addTransition(new Transition(13, 1, 3, 1, "Restart"));
        assertEquals(List.of("A workflow needs at least one DONE state"), errors());
    }

    @Test
    void v6TransitionToUnknownState() {
        w.addTransition(new Transition(12, 1, 2, 99, "Ship"));
        assertEquals(List.of("Transition 'Ship' points to an unknown state"), errors());
    }

    @Test
    void v7TwoTransitionsBetweenTheSameStates() {
        w.addTransition(new Transition(12, 1, 2, 3, "Merge"));
        assertEquals(List.of("Two transitions from 'In Review' to 'Done'"), errors());
    }

    @Test
    void v8UnreachableState() {
        w.addState(new State(4, 1, "QA", StateCategory.IN_PROGRESS, 3));
        w.addTransition(new Transition(12, 1, 4, 3, "Pass"));
        assertEquals(List.of("State 'QA' cannot be reached from 'To Do'"), errors());
    }

    @Test
    void v9DeadEnd() {
        w.addState(new State(4, 1, "Blocked", StateCategory.IN_PROGRESS, 3));
        w.addTransition(new Transition(12, 1, 2, 4, "Block"));
        assertEquals(List.of("State 'Blocked' is a dead end"), errors());
    }

    @Test
    void everyProblemIsReportedAtOnce() {
        w.setName("");
        w.addTransition(new Transition(12, 1, 2, 3, "Merge"));
        assertEquals(2, errors().size());
    }
}
