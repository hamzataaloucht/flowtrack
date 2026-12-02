package com.flowtrack.workflow.designer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Role;
import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.workflow.DefaultWorkflows;
import com.flowtrack.workflow.RequiredRoleGuard;
import com.flowtrack.workflow.Workflow;
import com.flowtrack.workflow.WorkflowValidator;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WorkflowDesignerTest {

    private WorkflowDesigner designer;
    private long progress;
    private long review;

    @BeforeEach
    void setUp() {
        Workflow scrum = DefaultWorkflows.scrum();
        progress = scrum.stateNamed("In Progress").orElseThrow().id();
        review = scrum.stateNamed("In Review").orElseThrow().id();
        designer = new WorkflowDesigner(scrum);
    }

    private List<String> names() {
        return designer.workflow().states().stream().map(State::name).toList();
    }

    @Test
    void addStateThenUndoAndRedo() {
        long qa = designer.newTempId();
        designer.run(Commands.addState(qa, "QA", StateCategory.IN_PROGRESS, 100, 300));
        assertEquals(5, names().size());
        assertEquals("Undo Add state 'QA'", designer.undoLabel());
        designer.undo();
        assertEquals(4, names().size());
        assertEquals("Redo Add state 'QA'", designer.redoLabel());
        designer.redo();
        assertTrue(names().contains("QA"));
        assertFalse(designer.canRedo());
    }

    @Test
    void tempIdsNeverClashWithExistingOnes() {
        long a = designer.newTempId();
        long b = designer.newTempId();
        assertTrue(a < 0 && b < a);
        assertTrue(designer.workflow().state(a).isEmpty());
    }

    @Test
    void renameKeepsTransitionsGuardsAndInitialState() {
        Workflow before = designer.workflow();
        int transitions = before.transitions().size();
        long todo = before.getInitialStateId();
        designer.run(Commands.renameState(todo, "Backlog"));
        designer.run(Commands.renameState(review, "Code review"));
        Workflow after = designer.workflow();
        assertEquals("Backlog", after.initialState().orElseThrow().name());
        assertEquals(transitions, after.transitions().size());
        long done = after.stateNamed("Done").orElseThrow().id();
        assertEquals(2, after.guardsOf(after.transitionBetween(review, done).orElseThrow().id()).size());
        assertEquals(List.of(), new WorkflowValidator().validate(after));
    }

    @Test
    void transitionsAndGuardsAreUndoable() {
        long t = designer.newTempId();
        designer.run(Commands.addTransition(t, review, progress, "Back"));
        designer.run(Commands.setGuards(t, List.of(new RequiredRoleGuard(Role.REVIEWER))));
        assertEquals(1, designer.workflow().guardsOf(t).size());
        designer.undo();
        designer.undo();
        assertTrue(designer.workflow().transitionBetween(review, progress).isPresent());
    }

    @Test
    void newCommandClearsRedoAndFailedCommandChangesNothing() {
        designer.run(Commands.removeState(review));
        designer.undo();
        designer.run(Commands.moveState(progress, 10, 20));
        assertFalse(designer.canRedo());
        int before = designer.workflow().transitions().size();
        long existing = designer.workflow().transitions().get(0).id();
        assertThrows(IllegalArgumentException.class, () -> designer.run(Commands.addTransition(existing, progress, review, "Dup")));
        assertEquals(before, designer.workflow().transitions().size());
        assertEquals("Undo Move state", designer.undoLabel());
    }

    @Test
    void savedClearsHistory() {
        designer.run(Commands.setInitialState(progress));
        assertTrue(designer.isDirty());
        designer.saved(designer.workflow());
        assertFalse(designer.isDirty());
        assertFalse(designer.canUndo());
        assertEquals("Undo", designer.undoLabel());
    }
}
