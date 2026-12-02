package com.flowtrack.workflow.designer;

import com.flowtrack.workflow.Workflow;

/*
 * Memento pattern: a frozen copy of the workflow taken just before a command runs.
 * Only the designer reads it back; nobody else can change it.
 */
final class WorkflowMemento {

    private final Workflow snapshot;
    private final String label;

    WorkflowMemento(Workflow workflow, String label) {
        this.snapshot = workflow.copy();
        this.label = label;
    }

    Workflow restore() {
        return snapshot.copy();
    }

    String label() {
        return label;
    }
}
