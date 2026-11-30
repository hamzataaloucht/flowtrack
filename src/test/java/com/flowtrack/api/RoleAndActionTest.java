package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoleAndActionTest {

    @Test
    void fourRoles_withReadableLabels() {
        assertEquals(4, Role.values().length);
        assertEquals("Reviewer", Role.REVIEWER.label());
    }

    @Test
    void tenActions_needAPermissionCheck() {
        assertEquals(10, Action.values().length);
        assertEquals(Action.MANAGE_USERS, Action.valueOf("MANAGE_USERS"));
    }
}
