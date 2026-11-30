package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class SprintTest {

    private static Sprint sprint(LocalDate start, LocalDate end) {
        return new Sprint(1, 2, "Sprint 3", null, start, end, 20, null, SprintStatus.PLANNED);
    }

    @Test
    void lengthIncludesBothDates() {
        assertEquals(5, sprint(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 20)).lengthInDays());
        assertEquals(1, sprint(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 16)).lengthInDays());
    }

    @Test
    void contains_isInclusiveAtBothEnds() {
        Sprint s = sprint(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 20));
        assertTrue(s.contains(LocalDate.of(2026, 11, 16)));
        assertTrue(s.contains(LocalDate.of(2026, 11, 20)));
        assertFalse(s.contains(LocalDate.of(2026, 11, 15)));
        assertFalse(s.contains(LocalDate.of(2026, 11, 21)));
    }

    @Test
    void missingGoalBecomesEmpty() {
        assertEquals("", sprint(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 20)).goal());
    }

    @Test
    void statusOnlyMovesForward() {
        assertTrue(SprintStatus.PLANNED.canMoveTo(SprintStatus.ACTIVE));
        assertTrue(SprintStatus.ACTIVE.canMoveTo(SprintStatus.CLOSED));
        assertFalse(SprintStatus.PLANNED.canMoveTo(SprintStatus.CLOSED));
        assertFalse(SprintStatus.CLOSED.canMoveTo(SprintStatus.PLANNED));
        assertFalse(SprintStatus.ACTIVE.canMoveTo(null));
    }
}
