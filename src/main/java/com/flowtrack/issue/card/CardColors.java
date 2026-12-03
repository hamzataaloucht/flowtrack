package com.flowtrack.issue.card;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.Priority;

// Colours of a card, as CSS values, so the view does not decide them itself.
public final class CardColors {

    private CardColors() {
    }

    // Left border of the card: red for the urgent ones, grey for the others.
    public static String border(Priority priority) {
        return switch (priority) {
            case HIGHEST -> "#c62828";
            case HIGH -> "#ef6c00";
            case MEDIUM -> "#1565c0";
            case LOW, LOWEST -> "#90a4ae";
        };
    }

    // Small mark in front of the key.
    public static String typeMark(IssueType type) {
        return switch (type) {
            case BUG -> "●";
            case STORY -> "■";
            case TASK -> "✓";
        };
    }

    public static String typeColor(IssueType type) {
        return switch (type) {
            case BUG -> "#d32f2f";
            case STORY -> "#2e7d32";
            case TASK -> "#1976d2";
        };
    }

    // The whole style of the card node.
    public static String style(Issue issue) {
        return "-fx-background-color: white; -fx-background-radius: 4; -fx-border-radius: 4;"
                + " -fx-border-color: #cfd8dc #cfd8dc #cfd8dc " + border(issue.getPriority()) + ";"
                + " -fx-border-width: 1 1 1 4; -fx-padding: 6;";
    }
}
