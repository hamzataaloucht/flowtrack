package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class IssueTest {

    private static Issue sample() {
        return Issue.builder().id(7).projectId(1).key("FT-7").type(IssueType.BUG)
                .title("Crash on empty title").priority(Priority.HIGH)
                .labels(Set.of("ui", "backend")).build();
    }

    @Test
    void newIssue_hasSafeDefaults() {
        Issue i = new Issue();
        assertEquals(IssueType.TASK, i.getType());
        assertEquals(Priority.MEDIUM, i.getPriority());
        assertEquals("", i.getTitle());
        assertEquals("", i.getDescription());
        assertTrue(i.getLabels().isEmpty());
        assertTrue(i.isInBacklog());
        assertFalse(i.isResolved());
    }

    @Test
    void builder_setsTheFields() {
        Issue i = sample();
        assertEquals("FT-7", i.getKey());
        assertEquals(IssueType.BUG, i.getType());
        assertEquals(Priority.HIGH, i.getPriority());
    }

    @Test
    void copy_isDeep() {
        Issue original = sample();
        Issue copy = original.copy();
        copy.setTitle("changed");
        copy.setLabels(Set.of("other"));
        assertEquals("Crash on empty title", original.getTitle());
        assertEquals(Set.of("backend", "ui"), original.getLabels());
        assertNotSame(original, copy);
    }

    @Test
    void labels_areCleanedSortedAndReadOnly() {
        Issue i = new Issue();
        i.setLabels(Set.of(" UI ", "Backend", "  "));
        assertEquals("[backend, ui]", i.getLabels().toString());
        assertThrows(UnsupportedOperationException.class, () -> i.getLabels().add("x"));
        i.setLabels(null);
        assertTrue(i.getLabels().isEmpty());
    }

    @Test
    void nullTextBecomesEmpty_butTypeAndPriorityAreRequired() {
        Issue i = new Issue();
        i.setDescription(null);
        assertEquals("", i.getDescription());
        assertThrows(NullPointerException.class, () -> i.setType(null));
        assertThrows(NullPointerException.class, () -> i.setPriority(null));
    }

    @Test
    void resolved_whenResolvedAtIsSet() {
        Issue i = new Issue();
        i.setResolvedAt(Instant.parse("2026-11-30T10:00:00Z"));
        assertTrue(i.isResolved());
    }

    @Test
    void equality_isById() {
        Issue a = Issue.builder().id(7).title("a").build();
        Issue b = Issue.builder().id(7).title("b").build();
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, Issue.builder().id(8).build());
    }
}
