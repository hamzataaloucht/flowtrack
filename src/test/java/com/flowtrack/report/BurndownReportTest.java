package com.flowtrack.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.flowtrack.api.Issue;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintService;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.testutil.InMemoryIssueService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BurndownReportTest {

    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);
    private static final Sprint SPRINT = new Sprint(7, 1, "Sprint 1", "", DEC_1, DEC_1.plusDays(4), 20, 10,
            SprintStatus.ACTIVE);

    private static Issue issue(int points, String resolved) {
        return Issue.builder().projectId(1).sprintId(7L).title("t").storyPoints(points)
                .resolvedAt(resolved == null ? null : Instant.parse(resolved)).build();
    }

    @Test
    void idealLine_goesFromTheTotalToZero() {
        List<BurndownReport.Point> p = BurndownReport.compute(SPRINT, List.of(issue(6, null), issue(4, null)),
                DEC_1.plusDays(10), ZoneOffset.UTC);
        assertEquals(5, p.size());
        assertEquals(List.of(10.0, 7.5, 5.0, 2.5, 0.0), p.stream().map(BurndownReport.Point::ideal).toList());
        assertEquals(DEC_1, p.get(0).day());
        assertEquals(DEC_1.plusDays(4), p.get(4).day());
    }

    @Test
    void remaining_dropsOnTheDayAnIssueIsResolved() {
        List<BurndownReport.Point> p = BurndownReport.compute(SPRINT,
                List.of(issue(6, "2026-12-02T15:00:00Z"), issue(4, "2026-12-03T23:59:00Z"), issue(3, null)),
                DEC_1.plusDays(4), ZoneOffset.UTC);
        assertEquals(List.of(13, 7, 3, 3, 3), p.stream().map(BurndownReport.Point::remaining).toList());
    }

    @Test
    void futureDays_haveNoRemainingValue() {
        List<BurndownReport.Point> p = BurndownReport.compute(SPRINT, List.of(issue(5, null)), DEC_1.plusDays(1),
                ZoneOffset.UTC);
        assertEquals(5, p.get(1).remaining());
        assertNull(p.get(2).remaining());
        assertNull(p.get(4).remaining());
    }

    @Test
    void theTimeZoneDecidesTheDay() {
        // 23:30 UTC on Dec 2 is already Dec 3 in UTC+1 (Morocco)
        List<BurndownReport.Point> p = BurndownReport.compute(SPRINT, List.of(issue(5, "2026-12-02T23:30:00Z")),
                DEC_1.plusDays(4), ZoneOffset.ofHours(1));
        assertEquals(5, p.get(1).remaining());
        assertEquals(0, p.get(2).remaining());
    }

    @Test
    void oneDaySprint_andEmptySprint() {
        Sprint oneDay = new Sprint(8, 1, "Hotfix", "", DEC_1, DEC_1, 0, null, SprintStatus.ACTIVE);
        List<BurndownReport.Point> p = BurndownReport.compute(oneDay, List.of(issue(2, null)), DEC_1, ZoneOffset.UTC);
        assertEquals(List.of(new BurndownReport.Point(DEC_1, 2.0, 2)), p);
        assertEquals(0.0, BurndownReport.compute(SPRINT, List.of(), DEC_1, ZoneOffset.UTC).get(0).ideal());
    }

    @Test
    void forSprint_readsTheSprintAndItsIssues() {
        InMemoryIssueService issues = new InMemoryIssueService();
        issues.add(issue(8, "2026-12-01T10:00:00Z"));
        issues.add(issue(2, null));
        SprintService sprints = new SprintService() {
            @Override
            public Optional<Sprint> findById(long id) {
                return id == 7 ? Optional.of(SPRINT) : Optional.empty();
            }

            @Override
            public List<Sprint> findByProject(long projectId) {
                return List.of(SPRINT);
            }

            @Override
            public Optional<Sprint> activeSprint(long projectId) {
                return Optional.of(SPRINT);
            }
        };
        BurndownReport report = new BurndownReport(sprints, issues,
                Clock.fixed(Instant.parse("2026-12-02T12:00:00Z"), ZoneOffset.UTC));
        List<BurndownReport.Point> p = report.forSprint(7);
        assertEquals(2, p.get(0).remaining());
        assertEquals(2, p.get(1).remaining());
        assertNull(p.get(2).remaining());
        assertThrows(NotFoundException.class, () -> report.forSprint(99));
    }
}
