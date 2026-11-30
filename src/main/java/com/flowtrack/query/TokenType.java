package com.flowtrack.query;

public enum TokenType {
    // values
    IDENT, STRING, NUMBER, DURATION,
    // operators and punctuation
    EQ, NEQ, LT, LTE, GT, GTE, TILDE, LPAREN, RPAREN, COMMA,
    // keywords (any case in the query)
    AND, OR, NOT, IN, IS, EMPTY, ORDER, BY, ASC, DESC,
    // always the last token, at the length of the input
    EOF;

    public boolean isValue() {
        return this == IDENT || this == STRING || this == NUMBER || this == DURATION;
    }
}
