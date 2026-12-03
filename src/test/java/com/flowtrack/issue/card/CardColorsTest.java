package com.flowtrack.issue.card;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.Priority;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CardColorsTest {

    @Test
    void urgentCards_areRedOrOrange_theOthersBlueOrGrey() {
        assertEquals("#c62828", CardColors.border(Priority.HIGHEST));
        assertEquals("#ef6c00", CardColors.border(Priority.HIGH));
        assertEquals("#1565c0", CardColors.border(Priority.MEDIUM));
        assertEquals(CardColors.border(Priority.LOW), CardColors.border(Priority.LOWEST));
    }

    @Test
    void eachTypeHasItsOwnMarkAndColor() {
        Set<String> marks = new HashSet<>();
        Set<String> colors = new HashSet<>();
        for (IssueType t : IssueType.values()) {
            marks.add(CardColors.typeMark(t));
            colors.add(CardColors.typeColor(t));
        }
        assertEquals(IssueType.values().length, marks.size());
        assertEquals(IssueType.values().length, colors.size());
    }

    @Test
    void style_usesThePriorityColorOnTheLeftBorder() {
        Issue bug = Issue.builder().title("Crash").priority(Priority.HIGHEST).build();
        Issue task = Issue.builder().title("Docs").priority(Priority.LOW).build();
        assertTrue(CardColors.style(bug).contains("#c62828;"));
        assertTrue(CardColors.style(bug).contains("-fx-border-width: 1 1 1 4;"));
        assertNotEquals(CardColors.style(bug), CardColors.style(task));
    }
}
