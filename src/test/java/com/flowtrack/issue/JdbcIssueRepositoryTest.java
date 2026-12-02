package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Role;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.testutil.TestDb;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdbcIssueRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    private TestDb t;
    private final JdbcIssueRepository repo = new JdbcIssueRepository();
    private long project;
    private long user;
    private long state;
    private long sprint;

    @BeforeEach
    void setUp() {
        t = TestDb.fresh();
        user = t.user("amine", Role.DEVELOPER);
        long wf = t.workflow("Scrum", "To Do", "Done");
        state = t.stateIds(wf).get(0);
        project = t.project("FT", wf, user);
        sprint = t.sprint(project, "Sprint 1", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 12), SprintStatus.PLANNED);
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    private Issue insert(String key, Priority p, Long sprintId, Instant resolved) {
        Issue i = Issue.builder().projectId(project).key(key).type(IssueType.BUG).title("Title " + key).priority(p)
                .stateId(state).reporterId(user).sprintId(sprintId).resolvedAt(resolved)
                .createdAt(NOW).updatedAt(NOW).build();
        return t.database().inTransaction(c -> repo.insert(c, i));
    }

    @Test
    void roundTripOfEveryFieldWithNullsAndLabels() {
        Issue i = Issue.builder().projectId(project).key("FT-1").type(IssueType.STORY).title("Export").description("CSV")
                .priority(Priority.HIGH).stateId(state).reporterId(user).assigneeId(user).sprintId(sprint).storyPoints(5)
                .labels(Set.of("ui", "api")).createdAt(NOW).updatedAt(NOW).build();
        Issue saved = t.database().inTransaction(c -> repo.insert(c, i));
        Issue read = t.database().withConnection(c -> repo.findById(c, saved.getId())).orElseThrow();
        assertEquals("FT-1", read.getKey());
        assertEquals(IssueType.STORY, read.getType());
        assertEquals("CSV", read.getDescription());
        assertEquals(Priority.HIGH, read.getPriority());
        assertEquals(Long.valueOf(user), read.getAssigneeId());
        assertEquals(Long.valueOf(sprint), read.getSprintId());
        assertEquals(Integer.valueOf(5), read.getStoryPoints());
        assertEquals(Set.of("api", "ui"), read.getLabels());
        assertEquals(NOW, read.getCreatedAt());
        assertNull(read.getComponentId());
        assertNull(read.getResolvedAt());
    }

    @Test
    void updateReplacesFieldsAndLabels() {
        Issue saved = insert("FT-1", Priority.LOW, null, null);
        saved.setTitle("New title");
        saved.setLabels(Set.of("backend"));
        saved.setStoryPoints(null);
        t.database().inTransaction(c -> {
            repo.update(c, saved);
            return null;
        });
        Issue read = t.database().withConnection(c -> repo.findById(c, saved.getId())).orElseThrow();
        assertEquals("New title", read.getTitle());
        assertEquals(Set.of("backend"), read.getLabels());
        assertEquals(1, t.count("issue_labels"));
    }

    @Test
    void findByIdsKeepsTheOrderAndSkipsUnknownIds() {
        Issue a = insert("FT-1", Priority.LOW, null, null);
        Issue b = insert("FT-2", Priority.LOW, null, null);
        List<Issue> found = t.database().withConnection(c -> repo.findByIds(c, List.of(b.getId(), 999L, a.getId())));
        assertEquals(List.of("FT-2", "FT-1"), found.stream().map(Issue::getKey).toList());
        assertTrue(t.database().withConnection(c -> repo.findByIds(c, List.of())).isEmpty());
    }

    @Test
    void backlogExcludesSprintAndResolvedIssuesHighestPriorityFirst() {
        insert("FT-1", Priority.LOW, null, null);
        insert("FT-2", Priority.HIGHEST, null, null);
        insert("FT-3", Priority.HIGHEST, sprint, null);
        insert("FT-4", Priority.HIGHEST, null, NOW);
        List<String> keys = t.database().withConnection(c -> repo.findBacklog(c, project)).stream().map(Issue::getKey).toList();
        assertEquals(List.of("FT-2", "FT-1"), keys);
        assertEquals(1, t.database().withConnection(c -> repo.findBySprint(c, sprint)).size());
        assertEquals(4, t.database().withConnection(c -> repo.findByProject(c, project)).size());
    }

    @Test
    void deleteRemovesTheIssueAndItsLabels() {
        Issue i = Issue.builder().projectId(project).key("FT-1").title("t").stateId(state).reporterId(user)
                .labels(Set.of("ui")).createdAt(NOW).updatedAt(NOW).build();
        Issue saved = t.database().inTransaction(c -> repo.insert(c, i));
        t.database().inTransaction(c -> {
            repo.delete(c, saved.getId());
            return null;
        });
        assertEquals(0, t.count("issues") + t.count("issue_labels"));
    }
}
