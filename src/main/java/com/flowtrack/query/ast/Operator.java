package com.flowtrack.query.ast;

// Operators of a condition. IN covers NOT IN too (InExpr has a negated flag).
public enum Operator {
    EQ("="),
    NEQ("!="),
    LT("<"),
    LTE("<="),
    GT(">"),
    GTE(">="),
    IN("IN"),
    CONTAINS("~");

    private final String symbol;

    Operator(String symbol) {
        this.symbol = symbol;
    }

    public String symbol() {
        return symbol;
    }

    // < <= > >= : only for fields that have an order (priority, points, dates)
    public boolean isOrdering() {
        return this == LT || this == LTE || this == GT || this == GTE;
    }
}
