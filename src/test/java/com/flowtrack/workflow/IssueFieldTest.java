package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IssueFieldTest {

    private static final Issue EMPTY = Issue.builder().id(1).title("Empty").build();
    private static final Issue FULL = Issue.builder().id(2).title("Full").description("Steps to reproduce")
            .assigneeId(4L).storyPoints(3).componentId(7L).sprintId(2L).build();

    @ParameterizedTest
    @CsvSource({"ASSIGNEE", "STORY_POINTS", "DESCRIPTION", "COMPONENT", "SPRINT"})
    void emptyIssueHasNothingFilledIn(IssueField field) {
        assertFalse(field.isFilledIn(EMPTY));
    }

    @ParameterizedTest
    @CsvSource({"ASSIGNEE", "STORY_POINTS", "DESCRIPTION", "COMPONENT", "SPRINT"})
    void fullIssueHasEverythingFilledIn(IssueField field) {
        assertTrue(field.isFilledIn(FULL));
    }

    @Test
    void blankDescriptionCountsAsEmpty() {
        Issue blank = Issue.builder().id(3).description("   ").build();
        assertFalse(IssueField.DESCRIPTION.isFilledIn(blank));
    }

    @Test
    void zeroStoryPointsIsFilledIn() {
        Issue zero = Issue.builder().id(4).storyPoints(0).build();
        assertTrue(IssueField.STORY_POINTS.isFilledIn(zero));
    }

    @Test
    void fromNameIgnoresCase() {
        assertEquals(Optional.of(IssueField.STORY_POINTS), IssueField.fromName("story_points"));
        assertEquals(Optional.empty(), IssueField.fromName("colour"));
        assertEquals(Optional.empty(), IssueField.fromName(null));
        assertEquals("Story points", IssueField.STORY_POINTS.label());
    }
}
