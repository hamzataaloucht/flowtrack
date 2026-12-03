package com.flowtrack.report;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintService;
import com.flowtrack.api.SprintStatus;
import java.util.List;

// Committed versus completed points of every closed sprint: the team's velocity.
public final class VelocityReport extends SprintReport<VelocityReport.Row> {

    public record Row(String sprint, int committed, int completed) {
    }

    public VelocityReport(SprintService sprints, IssueService issues) {
        super(sprints, issues);
    }

    @Override
    protected boolean includes(Sprint sprint) {
        return sprint.status() == SprintStatus.CLOSED;
    }

    @Override
    protected Row row(Sprint sprint, List<Issue> issuesOfSprint) {
        int completed = issuesOfSprint.stream().filter(Issue::isResolved).mapToInt(SprintReport::points).sum();
        int committed = sprint.committedPoints() == null ? 0 : sprint.committedPoints();
        return new Row(sprint.name(), committed, completed);
    }

    // Average completed points of the last closed sprints (at most 3), or 0 without history.
    public static double averageVelocity(List<Row> rows) {
        List<Row> last = rows.subList(Math.max(0, rows.size() - 3), rows.size());
        return last.stream().mapToInt(Row::completed).average().orElse(0);
    }
}
