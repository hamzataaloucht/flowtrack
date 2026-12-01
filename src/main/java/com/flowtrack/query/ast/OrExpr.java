package com.flowtrack.query.ast;

import java.util.Objects;

public record OrExpr(Expr left, Expr right) implements Expr {

    public OrExpr {
        Objects.requireNonNull(left, "left");
        Objects.requireNonNull(right, "right");
    }

    @Override
    public <R> R accept(ExprVisitor<R> visitor) {
        return visitor.visitOr(this);
    }
}
