package com.flowtrack.workflow;

import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Only a user with this role may do the move. An ADMIN counts as having every role.
public record RequiredRoleGuard(Role role) implements GuardRule {

    public RequiredRoleGuard {
        Objects.requireNonNull(role, "role");
    }

    @Override
    public GuardResult evaluate(GuardContext context) {
        User actor = context.actor();
        if (actor.hasRole(role)) {
            return GuardResult.pass();
        }
        return GuardResult.fail("Only " + withArticle(role.label()) + " can do this (you are " + rolesOf(actor) + ")");
    }

    @Override
    public GuardType type() {
        return GuardType.REQUIRED_ROLE;
    }

    @Override
    public String parameter() {
        return role.name();
    }

    @Override
    public String describe() {
        return "Only " + withArticle(role.label());
    }

    // "an Admin", "a Reviewer"
    private static String withArticle(String word) {
        return ("AEIOU".indexOf(word.charAt(0)) >= 0 ? "an " : "a ") + word;
    }

    // Roles in the order of the enum, e.g. "Reporter, Developer"
    private static String rolesOf(User user) {
        return Stream.of(Role.values())
                .filter(r -> user.roles().contains(r))
                .map(Role::label)
                .collect(Collectors.joining(", "));
    }
}
