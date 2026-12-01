package com.flowtrack.query.ast;

import java.util.Objects;

// field op value, e.g. priority >= high. position = where the field name starts.
public record ComparisonExpr(Field field, Operator op, Value value, int position) implements Expr {

    public ComparisonExpr {
        Objects.requireNonNull(field, "field");
        Objects.requireNonNull(op, "op");
        Objects.requireNonNull(value, "value");
    }

    @Override
    public <R> R accept(ExprVisitor<R> visitor) {
        return visitor.visitComparison(this);
    }
}
