package com.flowtrack.report;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/*
 * Burndown of one sprint: for each day, the ideal line (straight from the total to 0)
 * and the points still open at the end of that day. Days after today have no "remaining" value yet.
 */
public final class BurndownReport {

    public record Point(LocalDate day, double ideal, Integer remaining) {
    }

    private final SprintService sprints;
    private final IssueService issues;
    private final Clock clock;

    public BurndownReport(SprintService sprints, IssueService issues, Clock clock) {
        this.sprints = sprints;
        this.issues = issues;
        this.clock = clock;
    }

    public List<Point> forSprint(long sprintId) {
        Sprint s = sprints.findById(sprintId).orElseThrow(() -> new NotFoundException("Sprint " + sprintId + " not found"));
        return compute(s, issues.findBySprint(sprintId), LocalDate.now(clock), clock.getZone());
    }

    static List<Point> compute(Sprint sprint, List<Issue> issuesOfSprint, LocalDate today, ZoneId zone) {
        int total = issuesOfSprint.stream().mapToInt(SprintReport::points).sum();
        long lastIndex = ChronoUnit.DAYS.between(sprint.startDate(), sprint.endDate());
        List<Point> points = new ArrayList<>();
        for (long i = 0; i <= lastIndex; i++) {
            LocalDate day = sprint.startDate().plusDays(i);
            double ideal = lastIndex == 0 ? total : total * (1.0 - (double) i / lastIndex);
            Integer remaining = day.isAfter(today) ? null : total - doneBy(issuesOfSprint, day, zone);
            points.add(new Point(day, Math.round(ideal * 100) / 100.0, remaining));
        }
        return points;
    }

    private static int doneBy(List<Issue> issues, LocalDate day, ZoneId zone) {
        return issues.stream()
                .filter(i -> i.getResolvedAt() != null && !i.getResolvedAt().atZone(zone).toLocalDate().isAfter(day))
                .mapToInt(SprintReport::points)
                .sum();
    }
}
