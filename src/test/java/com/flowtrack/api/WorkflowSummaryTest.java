package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WorkflowSummaryTest {

    @Test
    void builtInWorkflowsAreMarkedInLists() {
        assertEquals("Scrum (built-in)", new WorkflowSummary(1, "Scrum", true).toString());
        assertEquals("Team flow", new WorkflowSummary(3, "Team flow", false).toString());
    }
}
