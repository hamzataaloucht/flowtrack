package com.flowtrack.query;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

// SQL text with ? placeholders and the values to bind, in order. User text is never inside the SQL string.
public record SqlQuery(String sql, List<Object> parameters) {

    public SqlQuery {
        Objects.requireNonNull(sql, "sql");
        // List.copyOf refuses null values, and a parameter can never be null here, but we keep the order.
        parameters = Collections.unmodifiableList(new ArrayList<>(parameters));
    }
}
