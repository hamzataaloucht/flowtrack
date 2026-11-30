package com.flowtrack.issue;

import com.flowtrack.api.HistoryField;
import com.flowtrack.api.Issue;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/*
 * Compares two versions of an issue field by field, in the order of HistoryField.
 * Values follow the history contract: enums by name, priority by level, ids and numbers as text,
 * labels sorted and comma-separated, null stays null.
 */
public final class IssueDiff {

    private IssueDiff() {
    }

    public static List<FieldChange> diff(Issue before, Issue after) {
        List<FieldChange> changes = new ArrayList<>();
        add(changes, HistoryField.TITLE, before.getTitle(), after.getTitle());
        add(changes, HistoryField.DESCRIPTION, before.getDescription(), after.getDescription());
        add(changes, HistoryField.TYPE, before.getType().name(), after.getType().name());
        add(changes, HistoryField.PRIORITY, text(before.getPriority().level()), text(after.getPriority().level()));
        add(changes, HistoryField.STATE, text(before.getStateId()), text(after.getStateId()));
        add(changes, HistoryField.ASSIGNEE, text(before.getAssigneeId()), text(after.getAssigneeId()));
        add(changes, HistoryField.SPRINT, text(before.getSprintId()), text(after.getSprintId()));
        add(changes, HistoryField.STORY_POINTS, text(before.getStoryPoints()), text(after.getStoryPoints()));
        add(changes, HistoryField.LABELS, labels(before.getLabels()), labels(after.getLabels()));
        add(changes, HistoryField.COMPONENT, text(before.getComponentId()), text(after.getComponentId()));
        return changes;
    }

    private static void add(List<FieldChange> changes, HistoryField field, String oldValue, String newValue) {
        if (!Objects.equals(oldValue, newValue)) {
            changes.add(new FieldChange(field, oldValue, newValue));
        }
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }

    // Issue keeps its labels sorted, so joining them gives "api,ui". No label at all is null.
    static String labels(Set<String> labels) {
        return labels.isEmpty() ? null : String.join(",", labels);
    }
}
