package com.flowtrack.api;

import java.util.Objects;

// One column of the board / one node of the workflow graph.
public record State(long id, long workflowId, String name, StateCategory category,
                    int position, double x, double y) {

    public State {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(category, "category");
        if (position < 0) {
            throw new IllegalArgumentException("position must be >= 0, was " + position);
        }
    }

    public State(long id, long workflowId, String name, StateCategory category, int position) {
        this(id, workflowId, name, category, position, 0, 0);
    }

    public boolean isDone() {
        return category.isDone();
    }
}
