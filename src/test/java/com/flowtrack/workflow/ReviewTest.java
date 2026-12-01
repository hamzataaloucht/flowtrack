package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ReviewTest {

    private static final Instant NOW = Instant.parse("2026-11-30T10:00:00Z");

    @Test
    void approvalIsRecognised() {
        assertTrue(new Review(1, 7, 3, ReviewDecision.APPROVED, "ok", NOW).isApproval());
        assertFalse(new Review(2, 7, 3, ReviewDecision.CHANGES_REQUESTED, "fix tests", NOW).isApproval());
    }

    @Test
    void missingCommentBecomesEmpty() {
        assertEquals("", new Review(1, 7, 3, ReviewDecision.APPROVED, null, NOW).comment());
    }

    @Test
    void decisionAndTimeAreRequired() {
        assertThrows(NullPointerException.class, () -> new Review(1, 7, 3, null, "", NOW));
        assertThrows(NullPointerException.class, () -> new Review(1, 7, 3, ReviewDecision.APPROVED, "", null));
    }
}
