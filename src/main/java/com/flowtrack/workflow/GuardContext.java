package com.flowtrack.workflow;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Transition;
import com.flowtrack.api.User;
import java.util.List;
import java.util.Objects;
import java.util.function.LongFunction;

// Everything a guard may look at. userNames turns a user id into a name for the messages.
public record GuardContext(Issue issue, User actor, Transition transition, List<Review> reviews,
                           LongFunction<String> userNames) {

    public GuardContext {
        Objects.requireNonNull(issue, "issue");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(transition, "transition");
        reviews = reviews == null ? List.of() : List.copyOf(reviews);
        userNames = userNames == null ? id -> "user " + id : userNames;
    }

    public GuardContext(Issue issue, User actor, Transition transition, List<Review> reviews) {
        this(issue, actor, transition, reviews, null);
    }
}
