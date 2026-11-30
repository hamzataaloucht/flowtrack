package com.flowtrack.workflow;

import com.flowtrack.api.Issue;
import java.util.Locale;
import java.util.Optional;

// The fields a RequiredFieldGuard can ask for.
public enum IssueField {
    ASSIGNEE("Assignee"),
    STORY_POINTS("Story points"),
    DESCRIPTION("Description"),
    COMPONENT("Component"),
    SPRINT("Sprint");

    private final String label;

    IssueField(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    // A blank description counts as empty.
    public boolean isFilledIn(Issue issue) {
        switch (this) {
            case ASSIGNEE:
                return issue.getAssigneeId() != null;
            case STORY_POINTS:
                return issue.getStoryPoints() != null;
            case DESCRIPTION:
                return !issue.getDescription().isBlank();
            case COMPONENT:
                return issue.getComponentId() != null;
            case SPRINT:
                return issue.getSprintId() != null;
            default:
                throw new IllegalStateException("Unknown field " + this);
        }
    }

    public static Optional<IssueField> fromName(String name) {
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
