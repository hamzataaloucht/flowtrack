package com.flowtrack.testutil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueChangeListener;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Role;
import com.flowtrack.api.TransitionRefusedException;
import com.flowtrack.api.User;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class InMemoryIssueServiceTest {

    private final InMemoryIssueService service = new InMemoryIssueService("FT", 1);
    private final User amine = new User(3, "amine", "Amine", Set.of(Role.DEVELOPER), true);

    private Issue create(String title, Priority priority) {
        return service.create(new NewIssueRequest(1, IssueType.TASK, title, "", priority, null, null, null, null), amine);
    }

    @Test
    void createGivesIdsKeysAndInitialState() {
        Issue first = create("First", Priority.MEDIUM);
        Issue second = create("Second", Priority.MEDIUM);
        assertEquals("FT-1", first.getKey());
        assertEquals("FT-2", second.getKey());
        assertEquals(1, first.getStateId());
        assertEquals(3, first.getReporterId());
        assertEquals(first.getId() + 1, second.getId());
    }

    @Test
    void returnsCopiesSoTestsCannotChangeTheStore() {
        Issue issue = create("Original", Priority.MEDIUM);
        issue.setTitle("Changed outside");
        assertEquals("Original", service.findById(issue.getId()).orElseThrow().getTitle());
    }

    @Test
    void updateMoveAndSprint() {
        Issue issue = create("Login", Priority.HIGH);
        issue.setTitle("Login on Safari");
        service.update(issue, amine);
        service.moveTo(issue.getId(), 2, amine);
        service.assignToSprint(issue.getId(), 5L, amine);
        Issue saved = service.findById(issue.getId()).orElseThrow();
        assertEquals("Login on Safari", saved.getTitle());
        assertEquals(2, saved.getStateId());
        assertEquals(Long.valueOf(5), saved.getSprintId());
        assertEquals(1, service.findBySprint(5).size());
    }

    @Test
    void updateCannotChangeTheState() {
        Issue issue = create("Login", Priority.HIGH);
        issue.setStateId(3);
        assertThrows(IllegalArgumentException.class, () -> service.update(issue, amine));
    }

    @Test
    void refusedMoveThrowsAndChangesNothing() {
        Issue issue = create("Login", Priority.HIGH);
        service.refuseMovesWith("Needs 1 approved review (has 0)");
        TransitionRefusedException e = assertThrows(TransitionRefusedException.class, () -> service.moveTo(issue.getId(), 3, amine));
        assertEquals(List.of("Needs 1 approved review (has 0)"), e.reasons());
        assertEquals(1, service.findById(issue.getId()).orElseThrow().getStateId());
    }

    @Test
    void listenersAreCalledOncePerChangeAndCanBeRemoved() {
        List<String> heard = new ArrayList<>();
        IssueChangeListener listener = i -> heard.add(i.getKey());
        service.addListener(listener);
        Issue issue = create("Login", Priority.HIGH);
        service.moveTo(issue.getId(), 2, amine);
        service.removeListener(listener);
        service.moveTo(issue.getId(), 3, amine);
        assertEquals(List.of("FT-1", "FT-1"), heard);
    }

    @Test
    void findByIdsKeepsTheOrderAndSkipsUnknownIds() {
        Issue a = create("A", Priority.LOW);
        Issue b = create("B", Priority.LOW);
        List<Issue> found = service.findByIds(List.of(b.getId(), 99L, a.getId()));
        assertEquals(List.of("B", "A"), found.stream().map(Issue::getTitle).toList());
    }

    @Test
    void backlogHasHighestPriorityFirstWithoutSprintOrResolvedIssues() {
        create("Low", Priority.LOW);
        create("Highest", Priority.HIGHEST);
        Issue inSprint = create("In sprint", Priority.HIGHEST);
        service.assignToSprint(inSprint.getId(), 1L, amine);
        service.add(Issue.builder().projectId(1).title("Done").priority(Priority.HIGHEST)
                .resolvedAt(Instant.parse("2026-11-29T10:00:00Z")).build());
        assertEquals(List.of("Highest", "Low"), service.findBacklog(1).stream().map(Issue::getTitle).toList());
    }

    @Test
    void deleteRemovesAndUnknownIdIsNotFound() {
        Issue issue = create("Gone", Priority.LOW);
        service.delete(issue.getId(), amine);
        assertTrue(service.findById(issue.getId()).isEmpty());
        assertThrows(NotFoundException.class, () -> service.moveTo(42, 2, amine));
    }

    @Test
    void addKeepsGivenIdsAndKeys() {
        Issue added = service.add(Issue.builder().id(10).key("FT-10").projectId(1).title("Seeded").build());
        assertEquals(10, added.getId());
        assertEquals("FT-10", added.getKey());
        assertEquals(11, create("Next", Priority.LOW).getId());
    }
}
