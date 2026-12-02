package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Role;
import com.flowtrack.testutil.FakeSession;
import com.flowtrack.testutil.InMemoryIssueService;
import java.util.List;
import org.junit.jupiter.api.Test;

class BoardControllerTest {

    private final InMemoryIssueService issues = new InMemoryIssueService();
    private final BoardController controller = new BoardController(issues, FakeSession.as(3, "amine", Role.DEVELOPER));

    @Test
    void allowedDropMovesTheCard() {
        Issue i = issues.add(Issue.builder().projectId(1).title("Login").stateId(1).build());
        BoardController.DropResult r = controller.drop(i.getId(), 2);
        assertTrue(r.moved());
        assertEquals(2, issues.findById(i.getId()).orElseThrow().getStateId());
    }

    @Test
    void refusedDropGivesEveryReason() {
        Issue i = issues.add(Issue.builder().projectId(1).title("Login").stateId(1).build());
        issues.refuseMovesWith("Needs 1 approved review (has 0)", "Only a Reviewer can do this (you are Developer)");
        BoardController.DropResult r = controller.drop(i.getId(), 3);
        assertFalse(r.moved());
        assertEquals(2, r.messages().size());
    }

    @Test
    void unknownIssueBecomesAMessage() {
        BoardController.DropResult r = controller.drop(42, 2);
        assertFalse(r.moved());
        assertEquals(List.of("Issue 42 not found"), r.messages());
    }
}
