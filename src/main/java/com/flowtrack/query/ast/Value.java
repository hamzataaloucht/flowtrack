package com.flowtrack.query.ast;

import java.util.Objects;

// A value written by the user, with its position for error messages ("Unknown priority 'urgent'" @ 12).
public record Value(ValueKind kind, String text, int position) {

    public Value {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(text, "text");
    }
}
