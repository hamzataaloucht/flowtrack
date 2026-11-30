package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StoryPointsAndLabelsCheckTest {

    private static List<String> run(IssueCheck check, IssueDraft draft) {
        List<String> errors = new ArrayList<>();
        check.check(draft, errors);
        return errors;
    }

    @ParameterizedTest
    @CsvSource({"-1, false", "0, true", "100, true", "101, false"})
    void storyPointsBoundaries(int points, boolean valid) {
        List<String> errors = run(new StoryPointsCheck(), new IssueDraft("t", "", points, null));
        assertEquals(valid ? List.of() : List.of("Story points must be between 0 and 100"), errors);
    }

    @Test
    void noStoryPointsIsFine() {
        assertTrue(run(new StoryPointsCheck(), new IssueDraft("t", "", null, null)).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"ui, true", "back-end, true", "v2, true", "'Front End', false", "-ui, false", "UI, false", "a_b, false"})
    void labelFormat(String label, boolean valid) {
        List<String> errors = run(new LabelsCheck(), new IssueDraft("t", "", null, Set.of(label)));
        assertEquals(valid ? List.of() : List.of("Invalid label '" + label + "'"), errors);
    }

    @Test
    void labelLength() {
        assertTrue(run(new LabelsCheck(), new IssueDraft("t", "", null, Set.of("a".repeat(30)))).isEmpty());
        assertEquals(1, run(new LabelsCheck(), new IssueDraft("t", "", null, Set.of("a".repeat(31)))).size());
    }

    @Test
    void atMostTenLabels() {
        Set<String> labels = new HashSet<>();
        for (int i = 1; i <= 10; i++) {
            labels.add("l" + i);
        }
        assertTrue(run(new LabelsCheck(), new IssueDraft("t", "", null, labels)).isEmpty());
        labels.add("l11");
        assertEquals(List.of("Too many labels (max 10)"), run(new LabelsCheck(), new IssueDraft("t", "", null, labels)));
    }
}
