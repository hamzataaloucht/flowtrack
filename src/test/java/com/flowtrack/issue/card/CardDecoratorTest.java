package com.flowtrack.issue.card;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Priority;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CardDecoratorTest {

    private final Issue full = Issue.builder().id(3).key("FT-3").title("Login fails").priority(Priority.HIGHEST)
            .storyPoints(5).assigneeId(4L).labels(Set.of("ui", "auth")).build();
    private final Issue plain = Issue.builder().id(4).key("FT-4").title("Docs").priority(Priority.MEDIUM).build();

    @Test
    void basicCardHasTheKeyAndTitleOnly() {
        assertEquals("FT-3 Login fails", new BasicCard(full).title());
        assertEquals(List.of(), new BasicCard(full).badges());
    }

    @Test
    void standardCardStacksEveryBadgeInOrder() {
        CardContent card = Badges.standard(full, id -> "AA");
        assertEquals("FT-3 Login fails", card.title());
        assertEquals(List.of("Highest", "5 pts", "AA", "#auth #ui"), card.badges());
    }

    @Test
    void decoratorsWithNothingToShowAddNothing() {
        assertEquals(List.of(), Badges.standard(plain, id -> "AA").badges());
    }

    @Test
    void decoratorsCanBeCombinedFreely() {
        CardContent onlyPoints = Badges.points(new BasicCard(full), full);
        assertEquals(List.of("5 pts"), onlyPoints.badges());
        Issue one = Issue.builder().key("FT-9").storyPoints(1).build();
        assertEquals(List.of("1 pt"), Badges.points(new BasicCard(one), one).badges());
    }
}
