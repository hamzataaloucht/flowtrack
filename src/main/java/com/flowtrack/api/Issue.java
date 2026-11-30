package com.flowtrack.api;

import java.time.Instant;
import java.util.Collections;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/*
 * One bug, story or task. Mutable so the edit form can change it, but services always
 * work on a copy() (Prototype pattern). New issues are built with Issue.builder() (Builder pattern).
 * Two issues are equal when their ids are equal.
 */
public class Issue {

    private long id;
    private long projectId;
    private String key = "";
    private IssueType type = IssueType.TASK;
    private String title = "";
    private String description = "";
    private Priority priority = Priority.MEDIUM;
    private long stateId;
    private long reporterId;
    private Long assigneeId;
    private Long componentId;
    private Long sprintId;
    private Integer storyPoints;
    private Set<String> labels = new TreeSet<>();
    private Instant createdAt;
    private Instant updatedAt;
    private Instant resolvedAt;

    public static Builder builder() {
        return new Builder();
    }

    // Deep copy: changing the copy (labels included) never changes the original.
    public Issue copy() {
        Issue c = new Issue();
        c.id = id;
        c.projectId = projectId;
        c.key = key;
        c.type = type;
        c.title = title;
        c.description = description;
        c.priority = priority;
        c.stateId = stateId;
        c.reporterId = reporterId;
        c.assigneeId = assigneeId;
        c.componentId = componentId;
        c.sprintId = sprintId;
        c.storyPoints = storyPoints;
        c.labels = new TreeSet<>(labels);
        c.createdAt = createdAt;
        c.updatedAt = updatedAt;
        c.resolvedAt = resolvedAt;
        return c;
    }

    public boolean isResolved() {
        return resolvedAt != null;
    }

    public boolean isInBacklog() {
        return sprintId == null;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getProjectId() { return projectId; }
    public void setProjectId(long projectId) { this.projectId = projectId; }

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key == null ? "" : key; }

    public IssueType getType() { return type; }
    public void setType(IssueType type) { this.type = Objects.requireNonNull(type, "type"); }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title == null ? "" : title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description == null ? "" : description; }

    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = Objects.requireNonNull(priority, "priority"); }

    public long getStateId() { return stateId; }
    public void setStateId(long stateId) { this.stateId = stateId; }

    public long getReporterId() { return reporterId; }
    public void setReporterId(long reporterId) { this.reporterId = reporterId; }

    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }

    public Long getComponentId() { return componentId; }
    public void setComponentId(Long componentId) { this.componentId = componentId; }

    public Long getSprintId() { return sprintId; }
    public void setSprintId(Long sprintId) { this.sprintId = sprintId; }

    public Integer getStoryPoints() { return storyPoints; }
    public void setStoryPoints(Integer storyPoints) { this.storyPoints = storyPoints; }

    // Read-only view, always sorted; use setLabels to change them.
    public Set<String> getLabels() { return Collections.unmodifiableSet(labels); }

    public void setLabels(Set<String> labels) {
        TreeSet<String> clean = new TreeSet<>();
        if (labels != null) {
            for (String l : labels) {
                if (l != null && !l.isBlank()) {
                    clean.add(l.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        this.labels = clean;
    }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Issue other && id == other.id);
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }

    @Override
    public String toString() {
        return key + " " + title;
    }

    // Builder pattern: readable creation of an issue with many optional fields.
    public static final class Builder {
        private final Issue issue = new Issue();

        private Builder() {
        }

        public Builder id(long id) { issue.setId(id); return this; }
        public Builder projectId(long projectId) { issue.setProjectId(projectId); return this; }
        public Builder key(String key) { issue.setKey(key); return this; }
        public Builder type(IssueType type) { issue.setType(type); return this; }
        public Builder title(String title) { issue.setTitle(title); return this; }
        public Builder description(String description) { issue.setDescription(description); return this; }
        public Builder priority(Priority priority) { issue.setPriority(priority); return this; }
        public Builder stateId(long stateId) { issue.setStateId(stateId); return this; }
        public Builder reporterId(long reporterId) { issue.setReporterId(reporterId); return this; }
        public Builder assigneeId(Long assigneeId) { issue.setAssigneeId(assigneeId); return this; }
        public Builder componentId(Long componentId) { issue.setComponentId(componentId); return this; }
        public Builder sprintId(Long sprintId) { issue.setSprintId(sprintId); return this; }
        public Builder storyPoints(Integer storyPoints) { issue.setStoryPoints(storyPoints); return this; }
        public Builder labels(Set<String> labels) { issue.setLabels(labels); return this; }
        public Builder createdAt(Instant createdAt) { issue.setCreatedAt(createdAt); return this; }
        public Builder updatedAt(Instant updatedAt) { issue.setUpdatedAt(updatedAt); return this; }
        public Builder resolvedAt(Instant resolvedAt) { issue.setResolvedAt(resolvedAt); return this; }

        // Returns a copy, so the builder can be reused without sharing state.
        public Issue build() {
            return issue.copy();
        }
    }
}
