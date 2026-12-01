package com.flowtrack.query.ast;

import java.util.List;
import java.util.Objects;

// field [NOT] IN (v1, v2, ...)
public record InExpr(Field field, List<Value> values, boolean negated, int position) implements Expr {

    public InExpr {
        Objects.requireNonNull(field, "field");
        values = List.copyOf(values);
        if (values.isEmpty()) {
            throw new IllegalArgumentException("IN needs at least one value");
        }
    }

    @Override
    public <R> R accept(ExprVisitor<R> visitor) {
        return visitor.visitIn(this);
    }
}
