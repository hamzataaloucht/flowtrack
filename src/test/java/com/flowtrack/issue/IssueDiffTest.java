package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.HistoryEntry;
import com.flowtrack.api.HistoryField;
import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.Priority;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class IssueDiffTest {

    private final Issue before = Issue.builder().id(7).key("FT-7").type(IssueType.BUG).title("Login fails")
            .priority(Priority.HIGH).stateId(1).labels(Set.of("ui", "api")).build();

    @Test
    void noChangeGivesNothing() {
        assertTrue(IssueDiff.diff(before, before.copy()).isEmpty());
    }

    @Test
    void titleChangeGivesOneChange() {
        Issue after = before.copy();
        after.setTitle("Login fails on Safari");
        assertEquals(List.of(new FieldChange(HistoryField.TITLE, "Login fails", "Login fails on Safari")),
                IssueDiff.diff(before, after));
    }

    @Test
    void priorityIsWrittenAsItsLevel() {
        Issue after = before.copy();
        after.setPriority(Priority.LOW);
        assertEquals(List.of(new FieldChange(HistoryField.PRIORITY, "4", "2")), IssueDiff.diff(before, after));
    }

    @Test
    void assigneeFromNobodyToFive() {
        Issue after = before.copy();
        after.setAssigneeId(5L);
        assertEquals(List.of(new FieldChange(HistoryField.ASSIGNEE, null, "5")), IssueDiff.diff(before, after));
    }

    @Test
    void labelsAreSortedAndCommaSeparated() {
        Issue after = before.copy();
        after.setLabels(Set.of("api"));
        assertEquals(List.of(new FieldChange(HistoryField.LABELS, "api,ui", "api")), IssueDiff.diff(before, after));
    }

    @Test
    void removingEveryLabelGivesNull() {
        Issue after = before.copy();
        after.setLabels(Set.of());
        assertEquals(List.of(new FieldChange(HistoryField.LABELS, "api,ui", null)), IssueDiff.diff(before, after));
    }

    @Test
    void threeFieldsGiveThreeChangesInHistoryFieldOrder() {
        Issue after = before.copy();
        after.setStoryPoints(5);
        after.setType(IssueType.STORY);
        after.setTitle("Login");
        List<HistoryField> fields = IssueDiff.diff(before, after).stream().map(FieldChange::field).toList();
        assertEquals(List.of(HistoryField.TITLE, HistoryField.TYPE, HistoryField.STORY_POINTS), fields);
    }

    @Test
    void typeStateSprintAndComponentUseNamesAndIds() {
        Issue after = before.copy();
        after.setType(IssueType.TASK);
        after.setStateId(2);
        after.setSprintId(3L);
        after.setComponentId(9L);
        assertEquals(List.of(new FieldChange(HistoryField.TYPE, "BUG", "TASK"),
                new FieldChange(HistoryField.STATE, "1", "2"),
                new FieldChange(HistoryField.SPRINT, null, "3"),
                new FieldChange(HistoryField.COMPONENT, null, "9")), IssueDiff.diff(before, after));
    }

    @Test
    void changeBecomesAHistoryEntry() {
        Instant at = Instant.parse("2026-11-30T10:00:00Z");
        HistoryEntry e = new FieldChange(HistoryField.PRIORITY, "3", "4").toEntry(7, 4, at);
        assertEquals(new HistoryEntry(0, 7, 4, HistoryField.PRIORITY, "3", "4", at), e);
    }
}
