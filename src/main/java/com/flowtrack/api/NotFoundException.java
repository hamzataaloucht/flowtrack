package com.flowtrack.api;

public class NotFoundException extends FlowTrackException {

    private static final long serialVersionUID = 1L;

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException of(String what, long id) {
        return new NotFoundException(what + " " + id + " not found");
    }
}
