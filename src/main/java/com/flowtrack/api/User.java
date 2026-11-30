package com.flowtrack.api;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

// A person using the app. Immutable; roles are copied so nobody can change them from outside.
public record User(long id, String username, String displayName, Set<Role> roles, boolean active) {

    public User {
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(displayName, "displayName");
        roles = Set.copyOf(Objects.requireNonNull(roles, "roles"));
        if (roles.isEmpty()) {
            throw new IllegalArgumentException("A user needs at least one role");
        }
    }

    // An ADMIN counts as having every role.
    public boolean hasRole(Role role) {
        Objects.requireNonNull(role, "role");
        return roles.contains(Role.ADMIN) || roles.contains(role);
    }

    // Two letters for the avatar on the board: first and last word, or the first two letters.
    public String initials() {
        String name = displayName.trim();
        if (name.isEmpty()) {
            return "?";
        }
        String[] words = name.split("\\s+");
        String result = words.length > 1
                ? words[0].substring(0, 1) + words[words.length - 1].substring(0, 1)
                : name.substring(0, Math.min(2, name.length()));
        return result.toUpperCase(Locale.ROOT);
    }
}
