package com.flowtrack.workflow;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Role;
import com.flowtrack.api.Transition;
import com.flowtrack.api.User;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Shared people and helpers for the guard tests.
final class GuardTestData {

    static final User AMINE = new User(3, "amine", "Amine", Set.of(Role.DEVELOPER), true);
    static final User HOUSSAM = new User(4, "houssam", "Houssam", Set.of(Role.REVIEWER), true);
    static final User YAHYA = new User(5, "yahya", "Yahya", Set.of(Role.REVIEWER), true);
    static final User ADMIN = new User(1, "admin", "Admin", Set.of(Role.ADMIN), true);
    static final Transition CLOSE = new Transition(10, 1, 3, 4, "Close");
    private static final Map<Long, String> NAMES = Map.of(1L, "admin", 3L, "amine", 4L, "houssam", 5L, "yahya");

    private GuardTestData() {
    }

    static Issue issue() {
        return Issue.builder().id(7).key("FT-7").title("Login fails").build();
    }

    static GuardContext context(Issue issue, User actor, List<Review> reviews) {
        return new GuardContext(issue, actor, CLOSE, reviews, NAMES::get);
    }

    static GuardContext context(Issue issue, User actor) {
        return context(issue, actor, List.of());
    }

    static Review review(long id, User reviewer, ReviewDecision decision, int minute) {
        return new Review(id, 7, reviewer.id(), decision, "", Instant.parse("2026-11-30T10:00:00Z").plusSeconds(60L * minute));
    }
}
