package com.flowtrack.testutil;

import com.flowtrack.api.Role;
import com.flowtrack.api.Session;
import com.flowtrack.api.User;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

// A session with a fixed user, for the tests of every part. No database, no password.
public final class FakeSession implements Session {

    private final List<Consumer<User>> listeners = new ArrayList<>();
    private User user;

    public FakeSession() {
    }

    public FakeSession(User user) {
        this.user = user;
    }

    // FakeSession.as(4, "amine", Role.DEVELOPER)
    public static FakeSession as(long id, String username, Role... roles) {
        String display = Character.toUpperCase(username.charAt(0)) + username.substring(1);
        return new FakeSession(new User(id, username, display, Set.of(roles), true));
    }

    @Override
    public User currentUser() {
        if (user == null) {
            throw new IllegalStateException("Nobody is logged in");
        }
        return user;
    }

    @Override
    public boolean isLoggedIn() {
        return user != null;
    }

    @Override
    public void login(User newUser) {
        this.user = newUser;
        listeners.forEach(l -> l.accept(newUser));
    }

    @Override
    public void logout() {
        this.user = null;
        listeners.forEach(l -> l.accept(null));
    }

    @Override
    public void addListener(Consumer<User> listener) {
        listeners.add(listener);
    }
}
