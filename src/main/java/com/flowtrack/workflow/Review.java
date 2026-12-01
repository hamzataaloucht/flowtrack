package com.flowtrack.workflow;

import java.time.Instant;
import java.util.Objects;

// One click on "Approve" or "Request changes". Every click is a new row: nothing is overwritten.
public record Review(long id, long issueId, long reviewerId, ReviewDecision decision,
                     String comment, Instant createdAt) {

    public Review {
        Objects.requireNonNull(decision, "decision");
        Objects.requireNonNull(createdAt, "createdAt");
        comment = comment == null ? "" : comment;
    }

    public boolean isApproval() {
        return decision == ReviewDecision.APPROVED;
    }
}
