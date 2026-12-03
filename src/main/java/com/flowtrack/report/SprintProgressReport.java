package com.flowtrack.report;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintService;
import com.flowtrack.api.SprintStatus;
import java.util.List;

// Where the active sprint stands: points done, points left, issues still open.
public final class SprintProgressReport extends SprintReport<SprintProgressReport.Row> {

    public record Row(String sprint, int totalPoints, int donePoints, int openIssues) {
        public int percentDone() {
            return totalPoints == 0 ? 0 : donePoints * 100 / totalPoints;
        }
    }

    public SprintProgressReport(SprintService sprints, IssueService issues) {
        super(sprints, issues);
    }

    @Override
    protected boolean includes(Sprint sprint) {
        return sprint.status() == SprintStatus.ACTIVE;
    }

    @Override
    protected Row row(Sprint sprint, List<Issue> issuesOfSprint) {
        int total = issuesOfSprint.stream().mapToInt(SprintReport::points).sum();
        int done = issuesOfSprint.stream().filter(Issue::isResolved).mapToInt(SprintReport::points).sum();
        int open = (int) issuesOfSprint.stream().filter(i -> !i.isResolved()).count();
        return new Row(sprint.name(), total, done, open);
    }
}
