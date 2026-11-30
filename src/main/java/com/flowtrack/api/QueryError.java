package com.flowtrack.api;

import java.util.Objects;

// A problem in a search query; position is the 0-based character index used for the red caret.
public record QueryError(String message, int position) {

    public QueryError {
        Objects.requireNonNull(message, "message");
        if (message.isBlank()) {
            throw new IllegalArgumentException("message must not be blank");
        }
        if (position < 0) {
            throw new IllegalArgumentException("position must be >= 0, was " + position);
        }
    }
}
