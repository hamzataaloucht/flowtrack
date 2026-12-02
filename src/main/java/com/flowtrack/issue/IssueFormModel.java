package com.flowtrack.issue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.Priority;
import com.flowtrack.api.ValidationException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/*
 * The Model of the issue form (MVC): what the user typed, as text, before it becomes an issue.
 * The JavaFX view binds its fields to it; errors() is shown under the form while typing.
 */
public final class IssueFormModel {

    private String title = "";
    private String description = "";
    private IssueType type = IssueType.TASK;
    private Priority priority = Priority.MEDIUM;
    private String storyPoints = "";
    private String labels = "";
    private Long assigneeId;

    private final IssueValidator validator = new IssueValidator();

    public static IssueFormModel of(Issue issue) {
        IssueFormModel f = new IssueFormModel();
        f.title = issue.getTitle();
        f.description = issue.getDescription();
        f.type = issue.getType();
        f.priority = issue.getPriority();
        f.storyPoints = issue.getStoryPoints() == null ? "" : issue.getStoryPoints().toString();
        f.labels = String.join(", ", issue.getLabels());
        f.assigneeId = issue.getAssigneeId();
        return f;
    }

    public void setTitle(String title) { this.title = title == null ? "" : title; }
    public void setDescription(String description) { this.description = description == null ? "" : description; }
    public void setType(IssueType type) { this.type = type; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public void setStoryPoints(String storyPoints) { this.storyPoints = storyPoints == null ? "" : storyPoints; }
    public void setLabels(String labels) { this.labels = labels == null ? "" : labels; }
    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
    public String getTitle() { return title; }
    public String getStoryPoints() { return storyPoints; }
    public String getLabels() { return labels; }

    // Every problem of the form right now; the Save button is enabled when it is empty.
    public List<String> errors() {
        List<String> errors = new ArrayList<>();
        Integer points = null;
        try {
            points = parsePoints();
        } catch (NumberFormatException e) {
            errors.add("Story points must be a number");
        }
        errors.addAll(validator.validate(new NewIssueRequest(0, type, title, description, priority, assigneeId,
                points, null, parseLabels())));
        return errors;
    }

    public NewIssueRequest toRequest(long projectId) {
        throwIfInvalid();
        return new NewIssueRequest(projectId, type, title.trim(), description, priority, assigneeId, parsePoints(), null,
                parseLabels());
    }

    // The edited copy of an existing issue (its state and sprint are kept).
    public Issue applyTo(Issue original) {
        throwIfInvalid();
        Issue edited = original.copy();
        edited.setTitle(title.trim());
        edited.setDescription(description);
        edited.setType(type);
        edited.setPriority(priority);
        edited.setStoryPoints(parsePoints());
        edited.setLabels(parseLabels());
        edited.setAssigneeId(assigneeId);
        return edited;
    }

    private void throwIfInvalid() {
        List<String> errors = errors();
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private Integer parsePoints() {
        String s = storyPoints.trim();
        return s.isEmpty() ? null : Integer.valueOf(s);
    }

    // "UI, backend,, ui" -> {ui, backend}: comma separated, trimmed, lowercase, no duplicates.
    private Set<String> parseLabels() {
        Set<String> result = new LinkedHashSet<>();
        Arrays.stream(labels.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                .map(s -> s.toLowerCase(Locale.ROOT)).forEach(result::add);
        return result;
    }
}
