package com.flowtrack.query.ast;

import java.util.Objects;

// field ~ text, e.g. text ~ "login" (search in title and description)
public record ContainsExpr(Field field, Value value, int position) implements Expr {

    public ContainsExpr {
        Objects.requireNonNull(field, "field");
        Objects.requireNonNull(value, "value");
    }

    @Override
    public <R> R accept(ExprVisitor<R> visitor) {
        return visitor.visitContains(this);
    }
}
