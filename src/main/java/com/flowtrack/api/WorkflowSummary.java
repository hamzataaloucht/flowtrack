package com.flowtrack.api;

import java.util.Objects;

// Light description of a workflow, for lists and combo boxes.
public record WorkflowSummary(long id, String name, boolean isDefault) {

    public WorkflowSummary {
        Objects.requireNonNull(name, "name");
    }

    @Override
    public String toString() {
        return isDefault ? name + " (built-in)" : name;
    }
}
