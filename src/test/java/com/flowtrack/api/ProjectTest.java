package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ProjectTest {

    @Test
    void issueKey_isProjectKeyDashNumber() {
        Project p = new Project(1, "FT", "FlowTrack App", null, 1, 1, Instant.EPOCH);
        assertEquals("FT-12", p.issueKey(12));
        assertEquals("", p.description());
    }

    @Test
    void keyAndNameAreRequired() {
        assertThrows(NullPointerException.class, () -> new Project(1, null, "n", "", 1, 1, Instant.EPOCH));
        assertThrows(NullPointerException.class, () -> new Project(1, "FT", null, "", 1, 1, Instant.EPOCH));
    }
}
