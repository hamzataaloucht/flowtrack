package com.flowtrack.app;

import com.flowtrack.api.Session;
import com.flowtrack.api.User;
import com.flowtrack.api.UserService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;

/*
 * What the login screen does, without JavaFX: check the fields, ask the user service,
 * open the session. After 5 wrong passwords in a row the form is locked for 30 seconds.
 * The password array is always wiped, whatever happens.
 */
public final class LoginModel {

    static final int MAX_FAILURES = 5;
    static final Duration LOCK = Duration.ofSeconds(30);

    private final UserService users;
    private final Session session;
    private final Clock clock;
    private int failures;
    private Instant lockedUntil = Instant.MIN;

    public LoginModel(UserService users, Session session, Clock clock) {
        this.users = users;
        this.session = session;
        this.clock = clock;
    }

    // Empty when the user is now logged in, otherwise the message to show under the form.
    public Optional<String> login(String username, char[] password) {
        try {
            Instant now = clock.instant();
            if (now.isBefore(lockedUntil)) {
                long seconds = Math.max(1, Duration.between(now, lockedUntil).toSeconds());
                return Optional.of("Too many attempts. Try again in " + seconds + " s");
            }
            if (username == null || username.isBlank()) {
                return Optional.of("Enter your username");
            }
            if (password == null || password.length == 0) {
                return Optional.of("Enter your password");
            }
            Optional<User> user = users.authenticate(username.trim(), password);
            if (user.isEmpty()) {
                failures++;
                if (failures >= MAX_FAILURES) {
                    failures = 0;
                    lockedUntil = now.plus(LOCK);
                    return Optional.of("Too many attempts. Try again in " + LOCK.toSeconds() + " s");
                }
                return Optional.of("Wrong username or password");
            }
            failures = 0;
            session.login(user.get());
            return Optional.empty();
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
        }
    }

    public void logout() {
        session.logout();
    }

    public boolean isLocked() {
        return clock.instant().isBefore(lockedUntil);
    }
}
