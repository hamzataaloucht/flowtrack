package com.flowtrack.api;

import java.util.List;

// Thrown by IssueService.moveTo when the workflow engine refuses a move.
public class TransitionRefusedException extends FlowTrackException {

    private static final long serialVersionUID = 1L;

    private final transient List<String> reasons;

    public TransitionRefusedException(List<String> reasons) {
        super("Move refused: " + String.join("; ", reasons));
        if (reasons.isEmpty()) {
            throw new IllegalArgumentException("A refused move needs at least one reason");
        }
        this.reasons = List.copyOf(reasons);
    }

    public List<String> reasons() {
        return reasons;
    }
}
