package com.flowtrack.report;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/*
 * Template Method pattern: generate() is the fixed recipe (take the project's sprints oldest first,
 * keep the ones this report cares about, make one row per sprint from its issues).
 * Each report only fills in the two steps that differ: which sprints, and what a row is.
 */
public abstract class SprintReport<R> {

    private final SprintService sprints;
    private final IssueService issues;

    protected SprintReport(SprintService sprints, IssueService issues) {
        this.sprints = sprints;
        this.issues = issues;
    }

    public final List<R> generate(long projectId) {
        List<Sprint> all = new ArrayList<>(sprints.findByProject(projectId));
        all.sort(Comparator.comparing(Sprint::startDate).thenComparingLong(Sprint::id));
        List<R> rows = new ArrayList<>();
        for (Sprint s : all) {
            if (includes(s)) {
                rows.add(row(s, issues.findBySprint(s.id())));
            }
        }
        return rows;
    }

    protected abstract boolean includes(Sprint sprint);

    protected abstract R row(Sprint sprint, List<Issue> issuesOfSprint);

    protected static int points(Issue i) {
        return i.getStoryPoints() == null ? 0 : i.getStoryPoints();
    }
}
