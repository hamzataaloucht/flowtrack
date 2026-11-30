package com.flowtrack.api;

import java.time.Instant;
import java.util.Objects;

// One row of the issue history: who changed what, and when. Values may be null (e.g. no assignee).
public record HistoryEntry(long id, long issueId, long userId, HistoryField field,
                           String oldValue, String newValue, Instant changedAt) {

    public HistoryEntry {
        Objects.requireNonNull(field, "field");
        Objects.requireNonNull(changedAt, "changedAt");
    }
}
