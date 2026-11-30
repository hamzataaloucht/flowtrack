package com.flowtrack.api;

import java.util.Objects;
import java.util.Set;

// What the "create issue" form sends to IssueService.create. Field rules are checked by the issue validator.
public record NewIssueRequest(long projectId, IssueType type, String title, String description,
                              Priority priority, Long assigneeId, Integer storyPoints,
                              Long componentId, Set<String> labels) {

    public NewIssueRequest {
        Objects.requireNonNull(type, "type");
        title = title == null ? "" : title;
        description = description == null ? "" : description;
        priority = priority == null ? Priority.MEDIUM : priority;
        labels = labels == null ? Set.of() : Set.copyOf(labels);
    }
}
