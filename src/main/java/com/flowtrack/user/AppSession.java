package com.flowtrack.user;

import com.flowtrack.api.Session;
import com.flowtrack.api.User;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

// The real session: AppContext creates one and gives it to the screens (no Singleton).
public final class AppSession implements Session {

    private final List<Consumer<User>> listeners = new CopyOnWriteArrayList<>();
    private User user;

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
        if (newUser == null || !newUser.active()) {
            throw new IllegalArgumentException("Only an active user can log in");
        }
        user = newUser;
        listeners.forEach(l -> l.accept(newUser));
    }

    @Override
    public void logout() {
        user = null;
        listeners.forEach(l -> l.accept(null));
    }

    @Override
    public void addListener(Consumer<User> listener) {
        listeners.add(listener);
    }
}
