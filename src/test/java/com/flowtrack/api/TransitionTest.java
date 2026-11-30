package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransitionTest {

    @Test
    void connects_onlyInItsOwnDirection() {
        Transition t = new Transition(1, 7, 10, 11, "Start");
        assertTrue(t.connects(10, 11));
        assertFalse(t.connects(11, 10));
    }

    @Test
    void nameIsRequired() {
        assertThrows(NullPointerException.class, () -> new Transition(1, 7, 10, 11, null));
    }
}
