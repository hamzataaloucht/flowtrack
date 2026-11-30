package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    private static User user(String displayName, Role... roles) {
        return new User(1, "u", displayName, Set.of(roles), true);
    }

    @Test
    void adminCountsAsEveryRole() {
        User admin = user("Admin", Role.ADMIN);
        for (Role r : Role.values()) {
            assertTrue(admin.hasRole(r));
        }
    }

    @Test
    void otherRoles_onlyHaveWhatTheyHave() {
        User dev = user("Hamza T", Role.DEVELOPER);
        assertTrue(dev.hasRole(Role.DEVELOPER));
        assertFalse(dev.hasRole(Role.REVIEWER));
        assertFalse(dev.hasRole(Role.ADMIN));
    }

    @Test
    void needsAtLeastOneRole() {
        assertThrows(IllegalArgumentException.class, () -> new User(1, "u", "U", Set.of(), true));
        assertThrows(NullPointerException.class, () -> new User(1, "u", "U", null, true));
    }

    @Test
    void rolesAreCopied_andReadOnly() {
        Set<Role> roles = new HashSet<>(Set.of(Role.REPORTER));
        User u = new User(1, "yahya", "Yahya T", roles, true);
        roles.add(Role.ADMIN);
        assertFalse(u.hasRole(Role.ADMIN));
        assertThrows(UnsupportedOperationException.class, () -> u.roles().add(Role.DEVELOPER));
    }

    @Test
    void initials_firstAndLastWord() {
        assertEquals("AA", user("Amine Abdellaoui", Role.DEVELOPER).initials());
        assertEquals("HG", user("  houssam   el gouina ", Role.DEVELOPER).initials());
    }

    @Test
    void initials_oneWordOrOneLetter() {
        assertEquals("YA", user("yahya", Role.DEVELOPER).initials());
        assertEquals("Y", user("y", Role.DEVELOPER).initials());
        assertEquals("?", user("   ", Role.DEVELOPER).initials());
    }
}
