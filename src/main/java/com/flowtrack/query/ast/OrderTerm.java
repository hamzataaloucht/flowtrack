package com.flowtrack.query.ast;

import java.util.Objects;

// One part of ORDER BY, e.g. "priority DESC".
public record OrderTerm(Field field, boolean descending, int position) {

    public OrderTerm {
        Objects.requireNonNull(field, "field");
    }

    @Override
    public String toString() {
        return field.fieldName() + (descending ? " DESC" : " ASC");
    }
}
