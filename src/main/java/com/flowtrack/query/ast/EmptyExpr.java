package com.flowtrack.query.ast;

import java.util.Objects;

// field IS [NOT] EMPTY
public record EmptyExpr(Field field, boolean negated, int position) implements Expr {

    public EmptyExpr {
        Objects.requireNonNull(field, "field");
    }

    @Override
    public <R> R accept(ExprVisitor<R> visitor) {
        return visitor.visitEmpty(this);
    }
}
