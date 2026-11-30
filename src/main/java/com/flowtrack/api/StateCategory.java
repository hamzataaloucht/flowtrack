package com.flowtrack.api;

// Reports only look at the category, so they work with any custom workflow.
public enum StateCategory {
    TODO("To do"),
    IN_PROGRESS("In progress"),
    DONE("Done");

    private final String label;

    StateCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean isDone() {
        return this == DONE;
    }
}
