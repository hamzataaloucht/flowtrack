package com.flowtrack.app;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Project;
import com.flowtrack.api.ProjectService;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintService;
import com.flowtrack.api.User;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/*
 * The "Home" tab: what the user should look at first, over all the projects.
 * My open issues (most urgent first), the urgent issues nobody took, and the sprints in progress.
 */
public final class DashboardModel {

    public record ProjectLine(String key, String name, int open, int urgentUnassigned, String sprint) {
    }

    private final ProjectService projects;
    private final IssueService issues;
    private final SprintService sprints;
    private final Clock clock;

    public DashboardModel(ProjectService projects, IssueService issues, SprintService sprints, Clock clock) {
        this.projects = projects;
        this.issues = issues;
        this.sprints = sprints;
        this.clock = clock;
    }

    // Open issues assigned to me in every project: highest priority first, then oldest first.
    public List<Issue> myOpenIssues(User me) {
        List<Issue> mine = new ArrayList<>();
        for (Project p : projects.findAll()) {
            issues.findByProject(p.id()).stream()
                    .filter(i -> !i.isResolved() && i.getAssigneeId() != null && i.getAssigneeId() == me.id())
                    .forEach(mine::add);
        }
        mine.sort(Comparator.comparing(Issue::getPriority).reversed()
                .thenComparing(Issue::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return mine;
    }

    // One line per project.
    public List<ProjectLine> projectLines() {
        List<ProjectLine> lines = new ArrayList<>();
        for (Project p : projects.findAll()) {
            List<Issue> open = issues.findByProject(p.id()).stream().filter(i -> !i.isResolved()).toList();
            int urgent = (int) open.stream()
                    .filter(i -> i.getAssigneeId() == null && i.getPriority().compareTo(Priority.HIGH) >= 0)
                    .count();
            lines.add(new ProjectLine(p.key(), p.name(), open.size(), urgent, sprintText(p.id())));
        }
        return lines;
    }

    // "Sprint 2 · 3 days left", "Sprint 2 · ends today", "Sprint 2 · 1 day late" or "no active sprint"
    String sprintText(long projectId) {
        Optional<Sprint> active = sprints.activeSprint(projectId);
        if (active.isEmpty()) {
            return "no active sprint";
        }
        long left = ChronoUnit.DAYS.between(LocalDate.now(clock), active.get().endDate());
        String when = left == 0 ? "ends today"
                : left > 0 ? left + (left == 1 ? " day left" : " days left")
                : -left + (left == -1 ? " day late" : " days late");
        return active.get().name() + " · " + when;
    }

    // Greeting line on top of the tab.
    public String greeting(User me) {
        int count = myOpenIssues(me).size();
        return "Hello " + me.displayName() + ", "
                + (count == 0 ? "nothing is assigned to you." : count + (count == 1 ? " issue is" : " issues are")
                + " assigned to you.");
    }
}
