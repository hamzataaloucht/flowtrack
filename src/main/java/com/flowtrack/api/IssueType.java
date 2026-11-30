package com.flowtrack.api;

import java.util.Locale;
import java.util.Optional;

public enum IssueType {
    BUG("Bug"),
    STORY("Story"),
    TASK("Task");

    private final String label;

    IssueType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    // Case-insensitive, used by the query language: "bug" gives BUG.
    public static Optional<IssueType> fromName(String s) {
        if (s == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(valueOf(s.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
