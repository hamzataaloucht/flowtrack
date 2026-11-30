package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class IssueTypeTest {

    @Test
    void fromName_ignoresCaseAndSpaces() {
        assertEquals(Optional.of(IssueType.BUG), IssueType.fromName("bug"));
        assertEquals(Optional.of(IssueType.STORY), IssueType.fromName(" Story "));
    }

    @Test
    void fromName_unknownOrNull_isEmpty() {
        assertTrue(IssueType.fromName("epic").isEmpty());
        assertTrue(IssueType.fromName("").isEmpty());
        assertTrue(IssueType.fromName(null).isEmpty());
    }

    @Test
    void label() {
        assertEquals("Bug", IssueType.BUG.label());
    }
}
