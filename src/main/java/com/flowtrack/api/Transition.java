package com.flowtrack.api;

import java.util.Objects;

// An allowed move between two states. Its guard rules live in the workflow package.
public record Transition(long id, long workflowId, long fromStateId, long toStateId, String name) {

    public Transition {
        Objects.requireNonNull(name, "name");
    }

    public boolean connects(long from, long to) {
        return fromStateId == from && toStateId == to;
    }
}
