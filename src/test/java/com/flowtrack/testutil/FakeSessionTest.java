package com.flowtrack.testutil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FakeSessionTest {

    @Test
    void asCreatesALoggedInUser() {
        FakeSession session = FakeSession.as(4, "amine", Role.DEVELOPER);
        assertTrue(session.isLoggedIn());
        assertEquals("amine", session.currentUser().username());
        assertEquals("Amine", session.currentUser().displayName());
        assertTrue(session.currentUser().hasRole(Role.DEVELOPER));
    }

    @Test
    void emptySessionHasNoUser() {
        FakeSession session = new FakeSession();
        assertFalse(session.isLoggedIn());
        assertThrows(IllegalStateException.class, session::currentUser);
    }

    @Test
    void listenersHearLoginAndLogout() {
        FakeSession session = new FakeSession();
        List<User> heard = new ArrayList<>();
        session.addListener(heard::add);
        User yahya = FakeSession.as(2, "yahya", Role.ADMIN).currentUser();
        session.login(yahya);
        session.logout();
        assertEquals(2, heard.size());
        assertEquals(yahya, heard.get(0));
        assertNull(heard.get(1));
        assertFalse(session.isLoggedIn());
    }
}
