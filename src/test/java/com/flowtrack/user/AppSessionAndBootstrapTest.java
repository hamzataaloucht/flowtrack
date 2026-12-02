package com.flowtrack.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.testutil.TestDb;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AppSessionAndBootstrapTest {

    @Test
    void sessionLogsInAndOutAndTellsListeners() {
        AppSession session = new AppSession();
        List<User> heard = new ArrayList<>();
        session.addListener(heard::add);
        assertFalse(session.isLoggedIn());
        assertThrows(IllegalStateException.class, session::currentUser);
        User amine = new User(3, "amine", "Amine", Set.of(Role.DEVELOPER), true);
        session.login(amine);
        assertEquals(amine, session.currentUser());
        session.logout();
        assertEquals(2, heard.size());
        assertNull(heard.get(1));
    }

    @Test
    void inactiveUserCannotLogIn() {
        assertThrows(IllegalArgumentException.class,
                () -> new AppSession().login(new User(3, "old", "Old", Set.of(Role.ADMIN), false)));
    }

    @Test
    void adminIsCreatedOnlyOnAnEmptyDatabase() {
        try (TestDb t = TestDb.fresh()) {
            PasswordHasher hasher = new PasswordHasher(1000);
            JdbcUserRepository repo = new JdbcUserRepository();
            BootstrapService boot = new BootstrapService(t.database(), repo, hasher, Clock.systemUTC());
            assertTrue(boot.createAdminIfNoUsers());
            assertFalse(boot.createAdminIfNoUsers());
            assertEquals(1, t.count("users"));
            UserServiceImpl users = new UserServiceImpl(t.database(), repo, hasher, Clock.systemUTC());
            User admin = users.authenticate("admin", "admin1234".toCharArray()).orElseThrow();
            assertTrue(admin.hasRole(Role.ADMIN));
        }
    }
}
