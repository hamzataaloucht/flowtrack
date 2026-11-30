package com.flowtrack.api;

// PLANNED -> ACTIVE -> CLOSED, never backwards.
public enum SprintStatus {
    PLANNED,
    ACTIVE,
    CLOSED;

    public boolean canMoveTo(SprintStatus next) {
        return next != null && next.ordinal() == ordinal() + 1;
    }
}
