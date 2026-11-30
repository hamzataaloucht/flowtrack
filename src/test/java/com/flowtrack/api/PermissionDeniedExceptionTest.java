package com.flowtrack.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Set;
import org.junit.jupiter.api.Test;

class PermissionDeniedExceptionTest {

    private final User amine = new User(4, "amine", "Amine A.", Set.of(Role.DEVELOPER), true);

    @Test
    void messageNamesTheUserAndTheAction() {
        PermissionDeniedException e = new PermissionDeniedException(amine, Action.DELETE_ISSUE);
        assertEquals("Amine A. is not allowed to delete issue", e.getMessage());
        assertEquals(Action.DELETE_ISSUE, e.action());
    }

    @Test
    void customMessageIsKept() {
        PermissionDeniedException e = new PermissionDeniedException(Action.EDIT_ISSUE, "Only the reporter can edit this issue");
        assertEquals("Only the reporter can edit this issue", e.getMessage());
        assertEquals(Action.EDIT_ISSUE, e.action());
    }

    @Test
    void isAFlowTrackException() {
        assertInstanceOf(FlowTrackException.class, new PermissionDeniedException(amine, Action.MANAGE_USERS));
    }

    @Test
    void actionIsRequired() {
        assertThrows(NullPointerException.class, () -> new PermissionDeniedException(null, "no"));
    }
}
