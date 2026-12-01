package com.flowtrack.query.ast;

import java.util.Objects;

public record NotExpr(Expr inner) implements Expr {

    public NotExpr {
        Objects.requireNonNull(inner, "inner");
    }

    @Override
    public <R> R accept(ExprVisitor<R> visitor) {
        return visitor.visitNot(this);
    }
}
