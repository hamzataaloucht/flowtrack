package com.flowtrack.query.ast;

import java.util.Objects;

public record AndExpr(Expr left, Expr right) implements Expr {

    public AndExpr {
        Objects.requireNonNull(left, "left");
        Objects.requireNonNull(right, "right");
    }

    @Override
    public <R> R accept(ExprVisitor<R> visitor) {
        return visitor.visitAnd(this);
    }
}
