package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StateTest {

    @Test
    void shortConstructor_putsTheStateAtTheOrigin() {
        State s = new State(1, 7, "QA", StateCategory.IN_PROGRESS, 3);
        assertEquals(0.0, s.x());
        assertEquals(0.0, s.y());
        assertEquals(3, s.position());
    }

    @Test
    void positionZeroIsTheFirstColumn_negativeIsRefused() {
        assertDoesNotThrow(() -> new State(1, 7, "To Do", StateCategory.TODO, 0));
        assertThrows(IllegalArgumentException.class, () -> new State(1, 7, "To Do", StateCategory.TODO, -1));
    }

    @Test
    void nameAndCategoryAreRequired() {
        assertThrows(NullPointerException.class, () -> new State(1, 7, null, StateCategory.TODO, 0));
        assertThrows(NullPointerException.class, () -> new State(1, 7, "X", null, 0));
    }

    @Test
    void isDone_followsTheCategory() {
        assertTrue(new State(4, 7, "Closed", StateCategory.DONE, 4).isDone());
        assertFalse(new State(2, 7, "In Review", StateCategory.IN_PROGRESS, 2).isDone());
    }
}
