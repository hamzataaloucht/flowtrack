package com.flowtrack.query;

import com.flowtrack.api.User;
import java.time.LocalDate;
import java.util.Objects;

// What a query needs besides its text: the project searched, who "me" is, and which day "-7d" counts from.
public record QueryContext(long projectId, User currentUser, LocalDate today) {

    public QueryContext {
        Objects.requireNonNull(currentUser, "currentUser");
        Objects.requireNonNull(today, "today");
    }
}
