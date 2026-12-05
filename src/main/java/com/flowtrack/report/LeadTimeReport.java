package com.flowtrack.report;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.IssueType;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/*
 * Lead time = from the creation of an issue to its resolution, in days.
 * One row per issue type that has resolved issues, plus the average of everything.
 */
public final class LeadTimeReport {

    public record Row(IssueType type, int resolved, double averageDays) {
    }

    private final IssueService issues;

    public LeadTimeReport(IssueService issues) {
        this.issues = issues;
    }

    public List<Row> generate(long projectId) {
        List<Issue> resolved = resolvedOf(projectId);
        List<Row> rows = new ArrayList<>();
        for (IssueType type : IssueType.values()) {
            List<Issue> ofType = resolved.stream().filter(i -> i.getType() == type).toList();
            if (!ofType.isEmpty()) {
                rows.add(new Row(type, ofType.size(), averageDays(ofType)));
            }
        }
        return rows;
    }

    // 0 when nothing is resolved yet.
    public double overallAverage(long projectId) {
        return averageDays(resolvedOf(projectId));
    }

    private List<Issue> resolvedOf(long projectId) {
        return issues.findByProject(projectId).stream()
                .filter(i -> i.getResolvedAt() != null && i.getCreatedAt() != null)
                .toList();
    }

    static double averageDays(List<Issue> resolved) {
        if (resolved.isEmpty()) {
            return 0;
        }
        double total = resolved.stream().mapToDouble(LeadTimeReport::days).sum();
        return Math.round(total / resolved.size() * 10) / 10.0;
    }

    static double days(Issue i) {
        return Duration.between(i.getCreatedAt(), i.getResolvedAt()).toMinutes() / (60.0 * 24);
    }
}
