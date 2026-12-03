package com.flowtrack.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintService;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.testutil.InMemoryIssueService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SprintReportsTest {

    private final InMemoryIssueService issues = new InMemoryIssueService();
    private List<Sprint> sprints;

    // A sprint service over a plain list is enough for the reports.
    private final SprintService service = new SprintService() {
        public Optional<Sprint> findById(long id) { return sprints.stream().filter(s -> s.id() == id).findFirst(); }
        public List<Sprint> findByProject(long projectId) { return sprints; }
        public Optional<Sprint> activeSprint(long projectId) { return Optional.empty(); }
    };

    private static Sprint sprint(long id, int startDay, Integer committed, SprintStatus status) {
        LocalDate start = LocalDate.of(2026, 11, startDay);
        return new Sprint(id, 1, "Sprint " + id, "", start, start.plusDays(6), 30, committed, status);
    }

    private void issue(long sprintId, int points, boolean done) {
        issues.add(Issue.builder().projectId(1).title("t").sprintId(sprintId).storyPoints(points)
                .resolvedAt(done ? Instant.parse("2026-11-20T10:00:00Z") : null).build());
    }

    @BeforeEach
    void setUp() {
        // Given newest first, like the real service: the report must sort them itself.
        sprints = List.of(sprint(3, 22, null, SprintStatus.ACTIVE), sprint(2, 15, 13, SprintStatus.CLOSED),
                sprint(1, 8, 10, SprintStatus.CLOSED));
        issue(1, 5, true);
        issue(1, 3, true);
        issue(2, 8, true);
        issue(3, 5, true);
        issue(3, 8, false);
    }

    @Test
    void velocityHasOneRowPerClosedSprintOldestFirst() {
        List<VelocityReport.Row> rows = new VelocityReport(service, issues).generate(1);
        assertEquals(List.of(new VelocityReport.Row("Sprint 1", 10, 8), new VelocityReport.Row("Sprint 2", 13, 8)), rows);
        assertEquals(8.0, VelocityReport.averageVelocity(rows), 0.001);
    }

    @Test
    void averageUsesTheLastThreeSprintsAndZeroWithoutHistory() {
        List<VelocityReport.Row> rows = List.of(new VelocityReport.Row("a", 0, 100), new VelocityReport.Row("b", 0, 3),
                new VelocityReport.Row("c", 0, 6), new VelocityReport.Row("d", 0, 9));
        assertEquals(6.0, VelocityReport.averageVelocity(rows), 0.001);
        assertEquals(0.0, VelocityReport.averageVelocity(List.of()), 0.001);
    }

    @Test
    void progressOfTheActiveSprint() {
        List<SprintProgressReport.Row> rows = new SprintProgressReport(service, issues).generate(1);
        assertEquals(1, rows.size());
        SprintProgressReport.Row r = rows.get(0);
        assertEquals(13, r.totalPoints());
        assertEquals(5, r.donePoints());
        assertEquals(1, r.openIssues());
        assertEquals(38, r.percentDone());
        assertTrue(new SprintProgressReport.Row("x", 0, 0, 0).percentDone() == 0);
    }
}
