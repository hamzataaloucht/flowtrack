package com.flowtrack.user;

import com.flowtrack.api.FlowTrackException;
import com.flowtrack.api.Role;
import com.flowtrack.api.Session;
import com.flowtrack.api.User;
import com.flowtrack.api.UserService;
import com.flowtrack.api.ValidationException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/*
 * What the "Users" screen does, without JavaFX. Every action gives back the message to show,
 * or empty when it worked. Two extra safety rules: an admin cannot lock himself out
 * (remove his own Admin role, or deactivate his own account).
 */
public final class UserAdminModel {

    private final UserService users;
    private final Session session;

    public UserAdminModel(UserService users, Session session) {
        this.users = users;
        this.session = session;
    }

    public List<User> users() {
        return users.findAll();
    }

    // "amine · Developer, Reviewer" (+ " · inactive")
    public static String describe(User u) {
        String roles = u.roles().stream().sorted().map(Role::label).reduce((a, b) -> a + ", " + b).orElse("");
        return u.displayName() + " (" + u.username() + ") · " + roles + (u.active() ? "" : " · inactive");
    }

    public Optional<String> create(String username, String displayName, char[] password, char[] confirm,
                                   Set<Role> roles) {
        try {
            if (!Arrays.equals(password, confirm)) {
                return Optional.of("The two passwords are different");
            }
            return attempt(() -> users.create(username, displayName, password, roles, session.currentUser()));
        } finally {
            PasswordHasher.clear(password);
            PasswordHasher.clear(confirm);
        }
    }

    public Optional<String> setRoles(long userId, Set<Role> roles) {
        User me = session.currentUser();
        if (userId == me.id() && me.roles().contains(Role.ADMIN) && !roles.contains(Role.ADMIN)) {
            return Optional.of("You cannot remove your own Admin role");
        }
        if (roles.isEmpty()) {
            return Optional.of("A user needs at least one role");
        }
        return attempt(() -> users.updateRoles(userId, roles, me));
    }

    public Optional<String> setActive(long userId, boolean active) {
        if (!active && userId == session.currentUser().id()) {
            return Optional.of("You cannot deactivate your own account");
        }
        return attempt(() -> users.setActive(userId, active, session.currentUser()));
    }

    // For every user, admin or not: his own password.
    public Optional<String> changeMyPassword(char[] current, char[] newPassword, char[] confirm) {
        try {
            if (!Arrays.equals(newPassword, confirm)) {
                return Optional.of("The two new passwords are different");
            }
            char[] copy = newPassword.clone();
            return attempt(() -> users.changePassword(session.currentUser().id(), current, copy));
        } finally {
            PasswordHasher.clear(newPassword);
            PasswordHasher.clear(confirm);
        }
    }

    private static Optional<String> attempt(Runnable action) {
        try {
            action.run();
            return Optional.empty();
        } catch (ValidationException e) {
            return Optional.of(String.join("\n", e.errors()));
        } catch (FlowTrackException e) {
            return Optional.of(e.getMessage());
        }
    }
}
