package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionsTest {

    @Test
    void allExceptions_areFlowTrackExceptions_soTheUiCanCatchOneType() {
        assertInstanceOf(FlowTrackException.class, new NotFoundException("x"));
        assertInstanceOf(FlowTrackException.class, new ValidationException("x"));
        assertInstanceOf(FlowTrackException.class, new TransitionRefusedException(List.of("x")));
        assertInstanceOf(RuntimeException.class, new FlowTrackException("x"));
    }

    @Test
    void flowTrackException_keepsTheCause() {
        Exception cause = new IllegalStateException("db down");
        assertSame(cause, new FlowTrackException("failed", cause).getCause());
    }

    @Test
    void notFound_of_buildsAReadableMessage() {
        assertEquals("Issue 42 not found", NotFoundException.of("Issue", 42).getMessage());
    }

    @Test
    void validation_keepsEveryError_inOrder() {
        ValidationException e = new ValidationException(List.of("Title is required", "Unknown assignee"));
        assertEquals(List.of("Title is required", "Unknown assignee"), e.errors());
        assertEquals("Title is required\nUnknown assignee", e.getMessage());
    }

    @Test
    void validation_errorsCannotBeChangedFromOutside() {
        List<String> errors = new ArrayList<>(List.of("a"));
        ValidationException e = new ValidationException(errors);
        errors.add("b");
        assertEquals(List.of("a"), e.errors());
        assertThrows(UnsupportedOperationException.class, () -> e.errors().add("c"));
    }

    @Test
    void validation_needsAtLeastOneError() {
        assertThrows(IllegalArgumentException.class, () -> new ValidationException(List.of()));
    }

    @Test
    void transitionRefused_keepsTheReasons() {
        TransitionRefusedException e = new TransitionRefusedException(List.of("Needs 1 approved review (has 0)"));
        assertEquals(List.of("Needs 1 approved review (has 0)"), e.reasons());
        assertTrue(e.getMessage().contains("Needs 1 approved review"));
    }

    @Test
    void transitionRefused_needsAtLeastOneReason() {
        assertThrows(IllegalArgumentException.class, () -> new TransitionRefusedException(List.of()));
    }
}
