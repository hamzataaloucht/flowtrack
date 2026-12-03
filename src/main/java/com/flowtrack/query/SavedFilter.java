package com.flowtrack.query;

import java.time.Instant;
import java.util.Objects;

// A query kept under a name, e.g. "My open bugs". projectId null = usable in every project.
public record SavedFilter(long id, long ownerId, Long projectId, String name, String queryText, boolean shared,
                          Instant createdAt) {

    public SavedFilter {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(queryText, "queryText");
    }
}
