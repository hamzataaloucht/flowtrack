package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.Transition;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class WorkflowLintTest {

    private static Workflow workflow() {
        Workflow w = new Workflow(1, "W", "", false);
        w.addState(new State(1, 1, "To Do", StateCategory.TODO, 0));
        w.addState(new State(2, 1, "Doing", StateCategory.IN_PROGRESS, 1));
        w.addState(new State(3, 1, "Done", StateCategory.DONE, 2));
        w.setInitialStateId(1);
        w.addTransition(new Transition(10, 1, 1, 2, "Start"));
        w.addTransition(new Transition(11, 1, 2, 3, "Finish"));
        return w;
    }

    @Test
    void theBuiltInWorkflows_haveNoWarning() {
        assertEquals(List.of(), WorkflowLint.warnings(DefaultWorkflows.scrum()));
        assertEquals(List.of(), WorkflowLint.warnings(DefaultWorkflows.bugTracking()));
        assertEquals(List.of(), WorkflowLint.warnings(workflow()));
    }

    @Test
    void aStateNobodyCanReach() {
        Workflow w = workflow();
        w.addState(new State(4, 1, "QA", StateCategory.IN_PROGRESS, 3));
        w.addTransition(new Transition(12, 1, 4, 3, "Pass"));
        assertEquals(List.of("'QA' cannot be reached from 'To Do'"), WorkflowLint.warnings(w));
    }

    @Test
    void aStateIssuesCanNeverLeave() {
        Workflow w = workflow();
        w.addState(new State(4, 1, "Blocked", StateCategory.IN_PROGRESS, 3));
        w.addTransition(new Transition(12, 1, 2, 4, "Block"));
        assertEquals(List.of("Issues in 'Blocked' can never leave it"), WorkflowLint.warnings(w));
    }

    @Test
    void noDoneState_andNoInitialState() {
        Workflow w = new Workflow(1, "W", "", false);
        w.addState(new State(1, 1, "Open", StateCategory.TODO, 0));
        w.addState(new State(2, 1, "Closed", StateCategory.IN_PROGRESS, 1));
        w.addTransition(new Transition(10, 1, 1, 2, "Close"));
        w.addTransition(new Transition(11, 1, 2, 1, "Reopen"));
        assertEquals(List.of("No initial state: new issues have nowhere to start",
                "No Done state: issues can never be resolved"), WorkflowLint.warnings(w));
    }

    @Test
    void emptyWorkflow() {
        assertEquals(List.of("The workflow has no state"), WorkflowLint.warnings(new Workflow(1, "W", "", false)));
    }

    @Test
    void reachable_followsTheArrows() {
        assertEquals(Set.of(1L, 2L, 3L), WorkflowLint.reachableFrom(workflow(), 1));
        assertEquals(Set.of(3L), WorkflowLint.reachableFrom(workflow(), 3));
    }
}
