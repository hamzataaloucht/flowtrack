package com.flowtrack.api;

import java.util.Locale;
import java.util.Objects;

// The user's roles do not allow the action. The UI shows the message as it is.
public class PermissionDeniedException extends FlowTrackException {
    private static final long serialVersionUID = 1L;

    private final Action action;

    public PermissionDeniedException(Action action, String message) {
        super(message);
        this.action = Objects.requireNonNull(action, "action");
    }

    // "Amine A. is not allowed to delete issue"
    public PermissionDeniedException(User user, Action action) {
        this(action, user.displayName() + " is not allowed to " + describe(action));
    }

    public Action action() {
        return action;
    }

    // DELETE_ISSUE -> "delete issue"
    static String describe(Action action) {
        return action.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
