package com.flowtrack.report;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.testutil.InMemoryIssueService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class LeadTimeReportTest {

    private final InMemoryIssueService issues = new InMemoryIssueService();
    private final LeadTimeReport report = new LeadTimeReport(issues);

    private void issue(IssueType type, String created, String resolved) {
        issues.add(Issue.builder().projectId(1).type(type).title("t").createdAt(Instant.parse(created))
                .resolvedAt(resolved == null ? null : Instant.parse(resolved)).build());
    }

    @Test
    void oneRowPerTypeWithResolvedIssues() {
        issue(IssueType.BUG, "2026-12-01T09:00:00Z", "2026-12-02T09:00:00Z");
        issue(IssueType.BUG, "2026-12-01T09:00:00Z", "2026-12-04T09:00:00Z");
        issue(IssueType.STORY, "2026-12-01T09:00:00Z", "2026-12-01T21:00:00Z");
        issue(IssueType.STORY, "2026-12-01T09:00:00Z", null);
        assertEquals(List.of(new LeadTimeReport.Row(IssueType.BUG, 2, 2.0), new LeadTimeReport.Row(IssueType.STORY, 1, 0.5)),
                report.generate(1));
        assertEquals(1.5, report.overallAverage(1));
    }

    @Test
    void nothingResolved_givesNoRowAndZero() {
        issue(IssueType.TASK, "2026-12-01T09:00:00Z", null);
        assertEquals(List.of(), report.generate(1));
        assertEquals(0.0, report.overallAverage(1));
        assertEquals(List.of(), report.generate(2));
    }

    @Test
    void daysAreRoundedToOneDecimal() {
        Issue i = Issue.builder().createdAt(Instant.parse("2026-12-01T00:00:00Z"))
                .resolvedAt(Instant.parse("2026-12-02T08:00:00Z")).build();
        assertEquals(1.0 + 8.0 / 24, LeadTimeReport.days(i));
        assertEquals(1.3, LeadTimeReport.averageDays(List.of(i)));
        assertEquals(0.0, LeadTimeReport.averageDays(List.of()));
    }
}
