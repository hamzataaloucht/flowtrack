package com.flowtrack.api;

import java.util.List;
import java.util.Objects;

// Answer of the workflow engine: allowed or not, and every reason why not.
public record TransitionCheck(boolean allowed, List<String> reasons) {

    private static final TransitionCheck OK = new TransitionCheck(true, List.of());

    public TransitionCheck {
        reasons = List.copyOf(Objects.requireNonNull(reasons, "reasons"));
        if (allowed && !reasons.isEmpty()) {
            throw new IllegalArgumentException("An allowed move has no reasons");
        }
        if (!allowed && reasons.isEmpty()) {
            throw new IllegalArgumentException("A refused move needs at least one reason");
        }
    }

    public static TransitionCheck ok() {
        return OK;
    }

    public static TransitionCheck refused(List<String> reasons) {
        return new TransitionCheck(false, reasons);
    }

    public static TransitionCheck refused(String reason) {
        return new TransitionCheck(false, List.of(reason));
    }
}
