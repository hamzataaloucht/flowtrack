package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.Transition;
import java.util.List;
import org.junit.jupiter.api.Test;

class WorkflowPlantUmlTest {

    @Test
    void smallWorkflow_isWrittenCompletely() {
        Workflow w = new Workflow(5, "Tiny", "", false);
        w.addState(new State(1, 5, "Open", StateCategory.TODO, 0));
        w.addState(new State(2, 5, "Closed", StateCategory.DONE, 1));
        w.setInitialStateId(1);
        w.addTransition(new Transition(10, 5, 1, 2, "Close"));
        w.setGuards(10, List.of(new RequiredFieldGuard(IssueField.ASSIGNEE)));
        w.addTransition(new Transition(11, 5, 2, 1, "Reopen"));
        assertEquals("@startuml\n"
                + "title Tiny\n"
                + "state \"Open\" as s1\n"
                + "state \"Closed\" as s2\n"
                + "[*] --> s1\n"
                + "s1 --> s2 : Close\\n[Assignee must be filled]\n"
                + "s2 --> s1 : Reopen\n"
                + "s2 --> [*]\n"
                + "@enduml\n", WorkflowPlantUml.of(w));
    }

    @Test
    void builtInScrum_hasEveryStateAndRule() {
        String uml = WorkflowPlantUml.of(DefaultWorkflows.scrum());
        assertTrue(uml.startsWith("@startuml\ntitle Scrum\n"));
        assertTrue(uml.contains("state \"In Review\" as n3\n"));
        assertTrue(uml.contains("[*] --> n1\n"));
        assertTrue(uml.contains(" : Approve\\n[Only a Reviewer; "));
        assertTrue(uml.contains("n4 --> [*]\n"));
        assertEquals(6, uml.lines().filter(l -> l.contains(" --> n")).count() - 1);
    }

    @Test
    void aliasesAndText_areSafeForPlantUml() {
        assertEquals("s12", WorkflowPlantUml.alias(12));
        assertEquals("n3", WorkflowPlantUml.alias(-3));
        assertEquals("Say 'hi' twice", WorkflowPlantUml.clean("Say \"hi\"\ntwice"));
    }
}
