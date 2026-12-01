package com.flowtrack.issue;

import com.flowtrack.api.HistoryEntry;
import com.flowtrack.api.HistoryField;
import java.time.Instant;
import java.util.Objects;

// One changed field, with the old and new values already written as the history contract says.
public record FieldChange(HistoryField field, String oldValue, String newValue) {

    public FieldChange {
        Objects.requireNonNull(field, "field");
    }

    // The history row for this change (id 0: not saved yet).
    public HistoryEntry toEntry(long issueId, long userId, Instant at) {
        return new HistoryEntry(0, issueId, userId, field, oldValue, newValue, at);
    }
}
