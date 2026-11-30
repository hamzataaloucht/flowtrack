package com.flowtrack.api;

// Base class of all our exceptions, so the UI can catch a single type.
public class FlowTrackException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public FlowTrackException(String message) {
        super(message);
    }

    public FlowTrackException(String message, Throwable cause) {
        super(message, cause);
    }
}
