package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.Priority;
import com.flowtrack.api.ValidationException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class IssueValidatorTest {

    private final IssueValidator validator = new IssueValidator();

    private static NewIssueRequest request(String title, Integer points, Set<String> labels) {
        return new NewIssueRequest(1, IssueType.BUG, title, "", Priority.HIGH, null, points, null, labels);
    }

    @Test
    void validRequestHasNoError() {
        assertTrue(validator.validate(request("Login fails", 3, Set.of("ui", "auth"))).isEmpty());
        assertDoesNotThrow(() -> validator.requireValid(request("Login fails", null, null)));
    }

    @Test
    void everyErrorIsReportedTogetherInChainOrder() {
        List<String> errors = validator.validate(request(" ", 101, Set.of("Front End")));
        assertEquals(List.of("Title is required", "Story points must be between 0 and 100", "Invalid label 'Front End'"), errors);
    }

    @Test
    void requireValidThrowsWithAllMessages() {
        ValidationException e = assertThrows(ValidationException.class, () -> validator.requireValid(request("", -1, null)));
        assertEquals(List.of("Title is required", "Story points must be between 0 and 100"), e.errors());
    }

    @Test
    void editedIssueIsCheckedToo() {
        Issue issue = Issue.builder().id(1).title("x".repeat(201)).storyPoints(5).build();
        assertEquals(List.of("Title is too long (max 200)"), validator.validate(issue));
        issue.setTitle("Short title");
        assertDoesNotThrow(() -> validator.requireValid(issue));
    }

    @Test
    void issueLabelsAreAlreadyLowercaseButSpacesStayInvalid() {
        Issue issue = Issue.builder().id(1).title("t").labels(Set.of("Front End")).build();
        assertEquals(List.of("Invalid label 'front end'"), validator.validate(issue));
    }
}
