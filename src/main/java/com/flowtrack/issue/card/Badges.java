package com.flowtrack.issue.card;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Priority;
import java.util.function.LongFunction;
import java.util.stream.Collectors;

// The four badge decorators of a card.
public final class Badges {

    private Badges() {
    }

    // "High" or "Highest" only: lower priorities would just be noise on the board.
    public static CardContent priority(CardContent card, Issue issue) {
        return new CardDecorator(card) {
            protected String badge() {
                return issue.getPriority().level() >= Priority.HIGH.level() ? issue.getPriority().label() : null;
            }
        };
    }

    public static CardContent points(CardContent card, Issue issue) {
        return new CardDecorator(card) {
            protected String badge() {
                Integer p = issue.getStoryPoints();
                return p == null ? null : p + (p == 1 ? " pt" : " pts");
            }
        };
    }

    // Initials of the assignee, e.g. "AA"; userInitials turns a user id into initials.
    public static CardContent assignee(CardContent card, Issue issue, LongFunction<String> userInitials) {
        return new CardDecorator(card) {
            protected String badge() {
                return issue.getAssigneeId() == null ? null : userInitials.apply(issue.getAssigneeId());
            }
        };
    }

    public static CardContent labels(CardContent card, Issue issue) {
        return new CardDecorator(card) {
            protected String badge() {
                return issue.getLabels().isEmpty() ? null
                        : issue.getLabels().stream().map(l -> "#" + l).collect(Collectors.joining(" "));
            }
        };
    }

    // The board's default card: every badge, in a fixed order.
    public static CardContent standard(Issue issue, LongFunction<String> userInitials) {
        CardContent card = new BasicCard(issue);
        card = priority(card, issue);
        card = points(card, issue);
        card = assignee(card, issue, userInitials);
        return labels(card, issue);
    }
}
