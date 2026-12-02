package com.flowtrack.workflow.designer;

import com.flowtrack.api.State;
import com.flowtrack.api.Transition;
import com.flowtrack.workflow.Workflow;
import java.util.ArrayDeque;
import java.util.Deque;

/*
 * The model behind the designer screen: the workflow being edited, with undo and redo.
 * Every change is a Command; before running it we keep a Memento of the workflow,
 * so Undo simply puts the previous copy back. Nothing is saved until the user clicks Save.
 */
public final class WorkflowDesigner {

    static final int MAX_UNDO = 50;

    private final Deque<WorkflowMemento> undo = new ArrayDeque<>();
    private final Deque<WorkflowMemento> redo = new ArrayDeque<>();
    private Workflow current;
    private long nextTempId;

    public WorkflowDesigner(Workflow start) {
        current = start.copy();
        long min = 0;
        for (State s : current.states()) {
            min = Math.min(min, s.id());
        }
        for (Transition t : current.transitions()) {
            min = Math.min(min, t.id());
        }
        nextTempId = min - 1;
    }

    // A copy: the screen draws it but cannot change the designer's workflow behind its back.
    public Workflow workflow() {
        return current.copy();
    }

    // Temporary id for a new state or transition (negative, replaced by a real id on save).
    public long newTempId() {
        return nextTempId--;
    }

    public void run(DesignerCommand command) {
        WorkflowMemento before = new WorkflowMemento(current, command.label());
        Workflow working = current.copy();
        command.execute(working);
        current = working;
        undo.push(before);
        if (undo.size() > MAX_UNDO) {
            undo.removeLast();
        }
        redo.clear();
    }

    public void undo() {
        if (undo.isEmpty()) {
            return;
        }
        WorkflowMemento m = undo.pop();
        redo.push(new WorkflowMemento(current, m.label()));
        current = m.restore();
    }

    public void redo() {
        if (redo.isEmpty()) {
            return;
        }
        WorkflowMemento m = redo.pop();
        undo.push(new WorkflowMemento(current, m.label()));
        current = m.restore();
    }

    public boolean canUndo() {
        return !undo.isEmpty();
    }

    public boolean canRedo() {
        return !redo.isEmpty();
    }

    // "Undo Add state 'QA'", or "Undo" when there is nothing to undo.
    public String undoLabel() {
        return undo.isEmpty() ? "Undo" : "Undo " + undo.peek().label();
    }

    public String redoLabel() {
        return redo.isEmpty() ? "Redo" : "Redo " + redo.peek().label();
    }

    // True when there are changes since the designer was opened or last saved.
    public boolean isDirty() {
        return !undo.isEmpty();
    }

    // After a save: the saved workflow (with real ids) becomes the new starting point.
    public void saved(Workflow savedWorkflow) {
        current = savedWorkflow.copy();
        undo.clear();
        redo.clear();
    }
}
