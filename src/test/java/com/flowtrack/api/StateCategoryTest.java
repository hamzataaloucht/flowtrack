package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StateCategoryTest {

    @Test
    void onlyDoneIsDone() {
        assertTrue(StateCategory.DONE.isDone());
        assertFalse(StateCategory.TODO.isDone());
        assertFalse(StateCategory.IN_PROGRESS.isDone());
    }

    @Test
    void labelsAreReadable() {
        assertEquals("In progress", StateCategory.IN_PROGRESS.label());
    }
}
