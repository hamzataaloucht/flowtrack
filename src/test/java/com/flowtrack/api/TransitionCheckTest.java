package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TransitionCheckTest {

    @Test
    void ok_isAllowedWithNoReasons() {
        TransitionCheck c = TransitionCheck.ok();
        assertTrue(c.allowed());
        assertTrue(c.reasons().isEmpty());
    }

    @Test
    void refused_keepsEveryReasonInOrder() {
        TransitionCheck c = TransitionCheck.refused(List.of("Only a Reviewer can do this (you are Developer)",
                "Needs 1 approved review (has 0)"));
        assertFalse(c.allowed());
        assertEquals(2, c.reasons().size());
        assertEquals("Needs 1 approved review (has 0)", c.reasons().get(1));
    }

    @Test
    void refusedWithOneReason() {
        assertEquals(List.of("No transition from 'To Do' to 'Done'"),
                TransitionCheck.refused("No transition from 'To Do' to 'Done'").reasons());
    }

    @Test
    void refusedNeedsAReason_andAllowedHasNone() {
        assertThrows(IllegalArgumentException.class, () -> TransitionCheck.refused(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new TransitionCheck(true, List.of("x")));
    }

    @Test
    void reasonsCannotBeChangedFromOutside() {
        List<String> reasons = new ArrayList<>(List.of("a"));
        TransitionCheck c = TransitionCheck.refused(reasons);
        reasons.add("b");
        assertEquals(1, c.reasons().size());
        assertThrows(UnsupportedOperationException.class, () -> c.reasons().add("c"));
    }
}
