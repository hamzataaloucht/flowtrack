package com.flowtrack.api;

import java.time.Instant;

// A comment under an issue. editedAt is null until the author changes it.
public record Comment(long id, long issueId, long authorId, String body, Instant createdAt, Instant editedAt) {

    public boolean isEdited() {
        return editedAt != null;
    }
}
