package com.flowtrack.workflow;

import java.util.Locale;
import java.util.Optional;

// The four kinds of guard. The name is what is stored in transition_guards.guard_type.
public enum GuardType {
    REQUIRED_FIELD("Required field"),
    REQUIRED_ROLE("Required role"),
    APPROVED_REVIEW("Approved review"),
    ASSIGNEE_ONLY("Assignee only");

    private final String label;

    GuardType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Optional<GuardType> fromName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(valueOf(name.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
