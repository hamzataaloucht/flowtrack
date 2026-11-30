package com.flowtrack.query;

import java.util.Objects;

// One piece of the query. position is the 0-based index of its first character, for error carets.
public record Token(TokenType type, String text, int position) {

    public Token {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(text, "text");
    }

    // IDENT(points)@0 for values, NEQ@6 for the rest: easy to read in test failures.
    @Override
    public String toString() {
        return type.isValue() ? type + "(" + text + ")@" + position : type + "@" + position;
    }
}
