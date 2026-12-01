package com.flowtrack.api;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/*
 * Answers "is this user allowed to do this action?" from the permission table.
 * Only looks at roles: rules about one issue (e.g. the reporter may edit their own issue)
 * are checked in the services. A user with several roles gets the union; ADMIN can do everything.
 */
public final class Permissions {

    private static final Map<Role, Set<Action>> ALLOWED = new EnumMap<>(Role.class);

    static {
        ALLOWED.put(Role.REPORTER, Collections.unmodifiableSet(EnumSet.of(
                Action.CREATE_ISSUE, Action.MOVE_ISSUE, Action.COMMENT)));
        ALLOWED.put(Role.DEVELOPER, Collections.unmodifiableSet(EnumSet.of(
                Action.CREATE_ISSUE, Action.EDIT_ISSUE, Action.MOVE_ISSUE, Action.COMMENT, Action.PLAN_SPRINT)));
        ALLOWED.put(Role.REVIEWER, Collections.unmodifiableSet(EnumSet.of(
                Action.CREATE_ISSUE, Action.EDIT_ISSUE, Action.MOVE_ISSUE, Action.COMMENT, Action.REVIEW)));
        ALLOWED.put(Role.ADMIN, Collections.unmodifiableSet(EnumSet.allOf(Action.class)));
    }

    private Permissions() {
    }

    // An inactive account can do nothing.
    public static boolean can(User user, Action action) {
        if (user == null || !user.active()) {
            return false;
        }
        for (Role role : user.roles()) {
            if (ALLOWED.get(role).contains(action)) {
                return true;
            }
        }
        return false;
    }

    // Services call this first: it throws PermissionDeniedException when can(...) is false.
    public static void require(User user, Action action) {
        if (!can(user, action)) {
            if (user == null) {
                throw new PermissionDeniedException(action, "You must be logged in");
            }
            throw new PermissionDeniedException(user, action);
        }
    }
}
