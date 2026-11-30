package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class PriorityTest {

    @Test
    void fromLevel_boundaries() {
        assertEquals(Priority.LOWEST, Priority.fromLevel(1));
        assertEquals(Priority.HIGHEST, Priority.fromLevel(5));
        assertThrows(IllegalArgumentException.class, () -> Priority.fromLevel(0));
        assertThrows(IllegalArgumentException.class, () -> Priority.fromLevel(6));
    }

    @Test
    void levelsAreOrdered() {
        assertTrue(Priority.HIGH.level() > Priority.MEDIUM.level());
        assertEquals(4, Priority.HIGH.level());
    }

    @Test
    void fromName_ignoresCase() {
        assertEquals(Optional.of(Priority.HIGH), Priority.fromName("high"));
        assertEquals(Optional.of(Priority.HIGH), Priority.fromName("  HiGh "));
        assertTrue(Priority.fromName("urgent").isEmpty());
        assertTrue(Priority.fromName(null).isEmpty());
    }
}
