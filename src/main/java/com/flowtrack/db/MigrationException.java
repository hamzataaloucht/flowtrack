package com.flowtrack.db;

import com.flowtrack.api.FlowTrackException;

// The schema could not be brought up to date. The app shows the message and stops.
public class MigrationException extends FlowTrackException {
    private static final long serialVersionUID = 1L;

    public MigrationException(String message) {
        super(message);
    }

    public MigrationException(String message, Throwable cause) {
        super(message, cause);
    }
}
