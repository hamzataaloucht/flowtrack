package com.flowtrack.issue;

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

class IssueFormModelTest {

    @Test
    void validFormGivesARequest() {
        IssueFormModel f = new IssueFormModel();
        f.setTitle("  Login fails ");
        f.setType(IssueType.BUG);
        f.setPriority(Priority.HIGH);
        f.setStoryPoints(" 5 ");
        f.setLabels("UI, backend,, ui");
        assertTrue(f.errors().isEmpty());
        NewIssueRequest r = f.toRequest(7);
        assertEquals("Login fails", r.title());
        assertEquals(Integer.valueOf(5), r.storyPoints());
        assertEquals(Set.of("ui", "backend"), r.labels());
        assertEquals(7, r.projectId());
    }

    @Test
    void errorsWhileTyping() {
        IssueFormModel f = new IssueFormModel();
        f.setStoryPoints("five");
        assertEquals(List.of("Story points must be a number", "Title is required"), f.errors());
        assertThrows(ValidationException.class, () -> f.toRequest(1));
    }

    @Test
    void editKeepsStateAndSprint() {
        Issue original = Issue.builder().id(3).key("FT-3").title("Old").stateId(2).sprintId(5L).labels(Set.of("ui")).build();
        IssueFormModel f = IssueFormModel.of(original);
        assertEquals("ui", f.getLabels());
        f.setTitle("New title");
        f.setStoryPoints("");
        Issue edited = f.applyTo(original);
        assertEquals("New title", edited.getTitle());
        assertEquals(2, edited.getStateId());
        assertEquals(Long.valueOf(5), edited.getSprintId());
        assertEquals("Old", original.getTitle());
    }
}
