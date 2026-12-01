package com.flowtrack.api;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PermissionsTest {

    private static User with(Role... roles) {
        return new User(1, "user", "Some User", Set.of(roles), true);
    }

    // Every cell of the permission table: 10 actions x 4 roles.
    @ParameterizedTest
    @CsvSource({
        "CREATE_ISSUE, REPORTER, true", "CREATE_ISSUE, DEVELOPER, true", "CREATE_ISSUE, REVIEWER, true", "CREATE_ISSUE, ADMIN, true",
        "EDIT_ISSUE, REPORTER, false", "EDIT_ISSUE, DEVELOPER, true", "EDIT_ISSUE, REVIEWER, true", "EDIT_ISSUE, ADMIN, true",
        "DELETE_ISSUE, REPORTER, false", "DELETE_ISSUE, DEVELOPER, false", "DELETE_ISSUE, REVIEWER, false", "DELETE_ISSUE, ADMIN, true",
        "MOVE_ISSUE, REPORTER, true", "MOVE_ISSUE, DEVELOPER, true", "MOVE_ISSUE, REVIEWER, true", "MOVE_ISSUE, ADMIN, true",
        "COMMENT, REPORTER, true", "COMMENT, DEVELOPER, true", "COMMENT, REVIEWER, true", "COMMENT, ADMIN, true",
        "REVIEW, REPORTER, false", "REVIEW, DEVELOPER, false", "REVIEW, REVIEWER, true", "REVIEW, ADMIN, true",
        "PLAN_SPRINT, REPORTER, false", "PLAN_SPRINT, DEVELOPER, true", "PLAN_SPRINT, REVIEWER, false", "PLAN_SPRINT, ADMIN, true",
        "CREATE_PROJECT, REPORTER, false", "CREATE_PROJECT, DEVELOPER, false", "CREATE_PROJECT, REVIEWER, false", "CREATE_PROJECT, ADMIN, true",
        "MANAGE_WORKFLOWS, REPORTER, false", "MANAGE_WORKFLOWS, DEVELOPER, false", "MANAGE_WORKFLOWS, REVIEWER, false", "MANAGE_WORKFLOWS, ADMIN, true",
        "MANAGE_USERS, REPORTER, false", "MANAGE_USERS, DEVELOPER, false", "MANAGE_USERS, REVIEWER, false", "MANAGE_USERS, ADMIN, true"
    })
    void permissionTable(Action action, Role role, boolean allowed) {
        assertEquals(allowed, Permissions.can(with(role), action));
    }

    @Test
    void twoRolesGiveTheUnion() {
        User both = with(Role.DEVELOPER, Role.REVIEWER);
        assertTrue(Permissions.can(both, Action.PLAN_SPRINT));
        assertTrue(Permissions.can(both, Action.REVIEW));
        assertFalse(Permissions.can(both, Action.DELETE_ISSUE));
    }

    @Test
    void inactiveUserCanDoNothing() {
        User off = new User(1, "old", "Old Account", Set.of(Role.ADMIN), false);
        assertFalse(Permissions.can(off, Action.COMMENT));
    }

    @Test
    void requireThrowsWithTheAction() {
        PermissionDeniedException e = assertThrows(PermissionDeniedException.class,
                () -> Permissions.require(with(Role.REPORTER), Action.DELETE_ISSUE));
        assertEquals(Action.DELETE_ISSUE, e.action());
        assertDoesNotThrow(() -> Permissions.require(with(Role.ADMIN), Action.DELETE_ISSUE));
    }

    @Test
    void nobodyLoggedInIsRefused() {
        assertFalse(Permissions.can(null, Action.CREATE_ISSUE));
        PermissionDeniedException e = assertThrows(PermissionDeniedException.class,
                () -> Permissions.require(null, Action.CREATE_ISSUE));
        assertEquals("You must be logged in", e.getMessage());
    }
}
