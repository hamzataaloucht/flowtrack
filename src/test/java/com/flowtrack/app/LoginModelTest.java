package com.flowtrack.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.user.AppSession;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LoginModelTest {

    private static final Instant T0 = Instant.parse("2026-12-03T09:00:00Z");

    private AppContext ctx;
    private AppSession session;
    private MutableClock clock;
    private LoginModel login;

    // A clock the test can move forward.
    private static final class MutableClock extends Clock {
        Instant now = T0;

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @BeforeEach
    void open() {
        clock = new MutableClock();
        ctx = AppContext.inMemory(clock);
        ctx.firstStart();
        session = ctx.session();
        login = new LoginModel(ctx.users(), session, clock);
    }

    @AfterEach
    void close() {
        ctx.close();
    }

    @Test
    void rightPassword_opensTheSession() {
        assertEquals(Optional.empty(), login.login(" admin ", "admin1234".toCharArray()));
        assertTrue(session.isLoggedIn());
        assertEquals("admin", session.currentUser().username());
        login.logout();
        assertFalse(session.isLoggedIn());
    }

    @Test
    void emptyFields_areCheckedFirst() {
        assertEquals(Optional.of("Enter your username"), login.login("  ", "x".toCharArray()));
        assertEquals(Optional.of("Enter your username"), login.login(null, "x".toCharArray()));
        assertEquals(Optional.of("Enter your password"), login.login("admin", new char[0]));
        assertEquals(Optional.of("Enter your password"), login.login("admin", null));
        assertFalse(session.isLoggedIn());
    }

    @Test
    void wrongPassword_saysSoWithoutTellingWhichPartIsWrong() {
        assertEquals(Optional.of("Wrong username or password"), login.login("admin", "nope".toCharArray()));
        assertEquals(Optional.of("Wrong username or password"), login.login("nobody", "admin1234".toCharArray()));
        assertFalse(session.isLoggedIn());
    }

    @Test
    void thePasswordIsWiped() {
        char[] pw = "admin1234".toCharArray();
        login.login("admin", pw);
        assertEquals("\0".repeat(9), new String(pw));
        char[] wrong = "bad".toCharArray();
        login.login("admin", wrong);
        assertEquals("\0".repeat(3), new String(wrong));
    }

    @Test
    void fiveFailures_lockTheFormFor30Seconds() {
        for (int i = 1; i < LoginModel.MAX_FAILURES; i++) {
            assertEquals(Optional.of("Wrong username or password"), login.login("admin", "bad".toCharArray()));
        }
        assertEquals(Optional.of("Too many attempts. Try again in 30 s"), login.login("admin", "bad".toCharArray()));
        assertTrue(login.isLocked());

        clock.now = T0.plusSeconds(20);
        assertEquals(Optional.of("Too many attempts. Try again in 10 s"), login.login("admin", "admin1234".toCharArray()));
        assertFalse(session.isLoggedIn());

        clock.now = T0.plusSeconds(31);
        assertFalse(login.isLocked());
        assertEquals(Optional.empty(), login.login("admin", "admin1234".toCharArray()));
    }

    @Test
    void aSuccess_resetsTheFailureCount() {
        for (int i = 1; i < LoginModel.MAX_FAILURES; i++) {
            login.login("admin", "bad".toCharArray());
        }
        assertEquals(Optional.empty(), login.login("admin", "admin1234".toCharArray()));
        assertEquals(Optional.of("Wrong username or password"), login.login("admin", "bad".toCharArray()));
        assertFalse(login.isLocked());
    }
}
