package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class NewIssueRequestTest {

    @Test
    void nullsBecomeDefaults() {
        NewIssueRequest r = new NewIssueRequest(1, IssueType.BUG, null, null, null, null, null, null, null);
        assertEquals("", r.title());
        assertEquals("", r.description());
        assertEquals(Priority.MEDIUM, r.priority());
        assertTrue(r.labels().isEmpty());
    }

    @Test
    void labelsAreCopied() {
        Set<String> labels = new HashSet<>(Set.of("ui"));
        NewIssueRequest r = new NewIssueRequest(1, IssueType.TASK, "t", "", Priority.LOW, null, 3, null, labels);
        labels.add("backend");
        assertEquals(Set.of("ui"), r.labels());
    }

    @Test
    void typeIsRequired() {
        assertThrows(NullPointerException.class,
                () -> new NewIssueRequest(1, null, "t", "", null, null, null, null, null));
    }
}
