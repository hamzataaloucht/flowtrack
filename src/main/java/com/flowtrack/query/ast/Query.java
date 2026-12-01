package com.flowtrack.query.ast;

import java.util.List;

// The whole query: an optional condition (null = every issue) and the ORDER BY terms.
public record Query(Expr where, List<OrderTerm> orderBy) {

    public Query {
        orderBy = orderBy == null ? List.of() : List.copyOf(orderBy);
    }

    public boolean hasCondition() {
        return where != null;
    }
}
