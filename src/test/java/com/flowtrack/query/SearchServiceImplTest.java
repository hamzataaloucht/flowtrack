package com.flowtrack.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.Priority;
import com.flowtrack.api.QuerySyntaxException;
import com.flowtrack.api.Role;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.api.User;
import com.flowtrack.db.Jdbc;
import com.flowtrack.testutil.InMemoryIssueService;
import com.flowtrack.testutil.TestDb;
import java.sql.PreparedStatement;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Real SQL on a real (in-memory) database; the issues themselves are loaded through InMemoryIssueService.
class SearchServiceImplTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);

    private TestDb t;
    private InMemoryIssueService issues;
    private SearchServiceImpl search;
    private long project;
    private long amine;
    private long yahya;
    private List<Long> states;
    private long sprint;
    private User me;

    @BeforeEach
    void seed() {
        t = TestDb.fresh();
        issues = new InMemoryIssueService();
        search = new SearchServiceImpl(t.database(), issues, new QueryCompiler(), CLOCK);
        amine = t.user("amine", Role.DEVELOPER);
        yahya = t.user("yahya", Role.DEVELOPER);
        long wf = t.workflow("Scrum", "To Do", "In Progress", "Done");
        states = t.stateIds(wf);
        project = t.project("FT", wf, amine);
        sprint = t.sprint(project, "Sprint 1", LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 11), SprintStatus.ACTIVE);
        me = new User(amine, "amine", "Amine", Set.of(Role.DEVELOPER), true);
        issue(1, IssueType.BUG, "Login fails on Safari", Priority.HIGH, 0, amine, 3, "2026-11-20", Set.of("ui", "auth"), true);
        issue(2, IssueType.STORY, "Export the board", Priority.MEDIUM, 1, yahya, 8, "2026-11-28", Set.of(), false);
        issue(3, IssueType.TASK, "Clean 100% of the logs", Priority.LOW, 2, null, null, "2026-11-29", Set.of("backend"), true);
        issue(4, IssueType.BUG, "Crash on start", Priority.HIGHEST, 1, amine, 5, "2026-11-30", Set.of("backend"), false);
    }

    @AfterEach
    void close() {
        t.close();
    }

    private void issue(long id, IssueType type, String title, Priority p, int state, Long assignee, Integer points,
                       String day, Set<String> labels, boolean inSprint) {
        Instant at = Instant.parse(day + "T09:00:00Z");
        t.database().inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO issues (id, project_id, issue_key, type, title, "
                    + "priority, state_id, reporter_id, assignee_id, story_points, sprint_id, created_at, updated_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setLong(1, id);
                ps.setLong(2, project);
                ps.setString(3, "FT-" + id);
                ps.setString(4, type.name());
                ps.setString(5, title);
                ps.setInt(6, p.level());
                ps.setLong(7, states.get(state));
                ps.setLong(8, amine);
                Jdbc.setNullableLong(ps, 9, assignee);
                Jdbc.setNullableInt(ps, 10, points);
                Jdbc.setNullableLong(ps, 11, inSprint ? sprint : null);
                Jdbc.setInstant(ps, 12, at);
                Jdbc.setInstant(ps, 13, at);
                ps.executeUpdate();
            }
            for (String label : labels) {
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO issue_labels (issue_id, label) VALUES (?, ?)")) {
                    ps.setLong(1, id);
                    ps.setString(2, label);
                    ps.executeUpdate();
                }
            }
            return null;
        });
        issues.add(Issue.builder().id(id).projectId(project).key("FT-" + id).type(type).title(title).priority(p)
                .stateId(states.get(state)).assigneeId(assignee).storyPoints(points).labels(labels)
                .createdAt(at).updatedAt(at).build());
    }

    private List<String> keys(String query) {
        return search.search(query, project, me).stream().map(Issue::getKey).toList();
    }

    @Test
    void emptyQueryGivesEveryIssueNewestUpdatedFirst() {
        assertEquals(List.of("FT-4", "FT-3", "FT-2", "FT-1"), keys(""));
    }

    @Test
    void queriesOnEveryKindOfField() {
        assertEquals(List.of("FT-4", "FT-1"), keys("type = bug"));
        assertEquals(List.of("FT-4", "FT-1"), keys("assignee = me"));
        assertEquals(List.of("FT-2"), keys("assignee = yahya"));
        assertEquals(List.of("FT-3"), keys("assignee IS EMPTY"));
        assertEquals(List.of("FT-4", "FT-1"), keys("priority >= high"));
        assertEquals(List.of("FT-4", "FT-2"), keys("status = \"in progress\""));
        assertEquals(List.of("FT-4", "FT-3"), keys("label = backend"));
        assertEquals(List.of("FT-2"), keys("label IS EMPTY"));
        assertEquals(List.of("FT-3", "FT-1"), keys("sprint = current"));
        assertEquals(List.of("FT-4", "FT-2"), keys("points >= 5"));
        assertEquals(List.of("FT-4", "FT-3"), keys("created >= -2d"));
        assertEquals(List.of("FT-1"), keys("text ~ safari"));
        assertEquals(List.of("FT-3"), keys("text ~ \"100%\""));
    }

    @Test
    void notEqualsKeepsEmptyFields() {
        assertEquals(List.of("FT-3", "FT-2"), keys("assignee != amine"));
    }

    @Test
    void orderByIsApplied() {
        assertEquals(List.of("FT-4", "FT-1", "FT-2", "FT-3"), keys("ORDER BY priority DESC"));
        assertEquals(List.of("FT-1", "FT-4"), keys("type = bug ORDER BY created"));
    }

    @Test
    void injectionTextFindsNothingAndBreaksNothing() {
        assertTrue(keys("text ~ \"x'); DROP TABLE issues; --\"").isEmpty());
        assertEquals(4, t.count("issues"));
    }

    @Test
    void otherProjectsAreNeverReturned() {
        long other = t.project("OT", t.workflow("Other", "Open", "Closed"), yahya);
        assertTrue(search.search("", other, me).isEmpty());
    }

    @Test
    void invalidQueryThrowsAndValidateExplains() {
        assertThrows(QuerySyntaxException.class, () -> search.search("type > bug", project, me));
        assertEquals("Operator '>' cannot be used with field 'type'",
                search.validate("type > bug", project, me).orElseThrow().message());
        assertTrue(search.validate("type = bug", project, me).isEmpty());
    }
}
