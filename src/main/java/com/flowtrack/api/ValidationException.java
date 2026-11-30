package com.flowtrack.api;

import java.util.List;

// Input is invalid. Carries every problem at once so the form can list them all.
public class ValidationException extends FlowTrackException {

    private static final long serialVersionUID = 1L;

    private final transient List<String> errors;

    public ValidationException(List<String> errors) {
        super(String.join("\n", checked(errors)));
        this.errors = List.copyOf(errors);
    }

    public ValidationException(String error) {
        this(List.of(error));
    }

    public List<String> errors() {
        return errors;
    }

    private static List<String> checked(List<String> errors) {
        if (errors == null || errors.isEmpty()) {
            throw new IllegalArgumentException("A validation error needs at least one message");
        }
        return errors;
    }
}
