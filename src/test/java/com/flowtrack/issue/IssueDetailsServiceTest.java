package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.flowtrack.api.HistoryEntry;
import com.flowtrack.api.HistoryField;
import com.flowtrack.api.HistoryService;
import com.flowtrack.api.Issue;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.Role;
import com.flowtrack.api.Transition;
import com.flowtrack.api.User;
import com.flowtrack.testutil.FakeSession;
import com.flowtrack.testutil.FakeWorkflowEngine;
import com.flowtrack.testutil.InMemoryIssueService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class IssueDetailsServiceTest {

    private final FakeWorkflowEngine engine = FakeWorkflowEngine.withStates("To Do", "In Progress", "Done");
    private final InMemoryIssueService issues = new InMemoryIssueService();
    private final User amine = FakeSession.as(3, "amine", Role.DEVELOPER).currentUser();

    // Two history lines for every issue: created, then moved.
    private final HistoryService history = new HistoryService() {
        @Override
        public List<HistoryEntry> historyOf(long issueId) {
            Instant t = Instant.parse("2026-12-01T09:00:00Z");
            return List.of(new HistoryEntry(1, issueId, 3, HistoryField.CREATED, null, null, t),
                    new HistoryEntry(2, issueId, 3, HistoryField.STATE, "1", "2", t.plusSeconds(60)));
        }

        @Override
        public String describe(HistoryEntry e) {
            return e.field() == HistoryField.CREATED ? "created" : "moved";
        }
    };

    private final IssueDetailsService service = new IssueDetailsService(issues, history, engine,
            id -> id == 3 ? "Amine" : "Yahya");

    @Test
    void details_collectEverythingForTheSidePanel() {
        Issue i = issues.add(Issue.builder().projectId(1).title("Login").stateId(2).reporterId(4).assigneeId(3L).build());
        IssueDetails d = service.details(i.getId(), amine);
        assertEquals(i.getKey(), d.issue().getKey());
        assertEquals("In Progress", d.stateName());
        assertEquals("Amine", d.assignee());
        assertEquals("Yahya", d.reporter());
        assertEquals(List.of("moved", "created"), d.history());
        assertEquals(List.of("To To Do", "To Done"), d.moves().stream().map(Transition::name).toList());
    }

    @Test
    void refusedMoves_areNotOffered() {
        engine.refuseMovesTo(engine.stateId("Done"), "Needs a review");
        Issue i = issues.add(Issue.builder().projectId(1).title("Login").stateId(2).reporterId(3).build());
        IssueDetails d = service.details(i.getId(), amine);
        assertEquals("Unassigned", d.assignee());
        assertEquals(List.of("To To Do"), d.moves().stream().map(Transition::name).toList());
    }

    @Test
    void unknownIssue_throws() {
        assertThrows(NotFoundException.class, () -> service.details(77, amine));
    }
}
