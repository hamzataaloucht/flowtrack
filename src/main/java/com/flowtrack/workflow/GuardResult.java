package com.flowtrack.workflow;

import java.util.Objects;

// The answer of one guard: passed, or failed with the message shown to the user.
public record GuardResult(boolean passed, String message) {

    private static final GuardResult PASS = new GuardResult(true, "");

    public GuardResult {
        Objects.requireNonNull(message, "message");
        if (!passed && message.isBlank()) {
            throw new IllegalArgumentException("A failed guard needs a message");
        }
    }

    public static GuardResult pass() {
        return PASS;
    }

    public static GuardResult fail(String message) {
        return new GuardResult(false, message);
    }
}
