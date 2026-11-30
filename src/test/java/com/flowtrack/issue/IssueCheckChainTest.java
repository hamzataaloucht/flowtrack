package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class IssueCheckChainTest {

    private static List<String> run(IssueCheck check, IssueDraft draft) {
        List<String> errors = new ArrayList<>();
        check.check(draft, errors);
        return errors;
    }

    private static IssueDraft titled(String title) {
        return new IssueDraft(title, "", null, null);
    }

    @Test
    void titleBoundaries() {
        assertEquals(List.of("Title is required"), run(new TitleCheck(), titled("")));
        assertEquals(List.of("Title is required"), run(new TitleCheck(), titled("    ")));
        assertTrue(run(new TitleCheck(), titled("x")).isEmpty());
        assertTrue(run(new TitleCheck(), titled("x".repeat(200))).isEmpty());
        assertEquals(List.of("Title is too long (max 200)"), run(new TitleCheck(), titled("x".repeat(201))));
    }

    @Test
    void titleIsTrimmedBeforeCounting() {
        assertTrue(run(new TitleCheck(), titled("  " + "x".repeat(200) + "  ")).isEmpty());
    }

    @Test
    void descriptionBoundaries() {
        assertTrue(run(new DescriptionCheck(), new IssueDraft("t", "d".repeat(10_000), null, null)).isEmpty());
        assertEquals(List.of("Description is too long"),
                run(new DescriptionCheck(), new IssueDraft("t", "d".repeat(10_001), null, null)));
    }

    @Test
    void chainRunsEveryLinkInOrder() {
        IssueCheck first = new TitleCheck();
        first.then(new DescriptionCheck());
        assertEquals(List.of("Title is required", "Description is too long"),
                run(first, new IssueDraft("", "d".repeat(10_001), null, null)));
    }

    @Test
    void nullsBecomeEmpty() {
        IssueDraft d = new IssueDraft(null, null, null, null);
        assertEquals("", d.title());
        assertEquals("", d.description());
        assertTrue(d.labels().isEmpty());
    }
}
