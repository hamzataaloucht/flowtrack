package com.flowtrack.api;

import java.util.function.Consumer;

// Who is logged in right now. One instance is created by AppContext and passed to whoever needs it
// (no Singleton: tests can create their own session with any user).
public interface Session {

    // Throws IllegalStateException when nobody is logged in.
    User currentUser();

    boolean isLoggedIn();

    // Called by the login screen after a successful authentication.
    void login(User user);

    void logout();

    // Called with the new user, or null after a logout.
    void addListener(Consumer<User> listener);
}
