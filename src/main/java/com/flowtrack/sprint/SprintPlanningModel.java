package com.flowtrack.sprint;

import com.flowtrack.api.FlowTrackException;
import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.Session;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.api.ValidationException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/*
 * What the sprint planning screen needs: the backlog, the open sprints with their load,
 * and the actions. Each action gives back the message to show, or empty when it worked,
 * so the screen never has to catch exceptions itself.
 */
public final class SprintPlanningModel {

    private final SprintServiceImpl sprints;
    private final IssueService issues;
    private final Session session;

    public SprintPlanningModel(SprintServiceImpl sprints, IssueService issues, Session session) {
        this.sprints = sprints;
        this.issues = issues;
        this.session = session;
    }

    public List<Issue> backlog(long projectId) {
        return issues.findBacklog(projectId);
    }

    // Planned and active sprints, the active one first.
    public List<Sprint> openSprints(long projectId) {
        return sprints.findByProject(projectId).stream()
                .filter(s -> s.status() != SprintStatus.CLOSED)
                .sorted((a, b) -> Boolean.compare(b.status() == SprintStatus.ACTIVE, a.status() == SprintStatus.ACTIVE))
                .toList();
    }

    public List<Issue> issuesOf(long sprintId) {
        return issues.findBySprint(sprintId);
    }

    public int load(long sprintId) {
        return issuesOf(sprintId).stream().mapToInt(SprintServiceImpl::points).sum();
    }

    // "13 / 20 pts", or "13 pts" when the sprint has no capacity.
    public String capacityText(Sprint s) {
        int load = load(s.id());
        return s.capacityPoints() > 0 ? load + " / " + s.capacityPoints() + " pts" : load + " pts";
    }

    public boolean overCapacity(Sprint s) {
        return s.capacityPoints() > 0 && load(s.id()) > s.capacityPoints();
    }

    // "Sprint 4" when the project already has 3 sprints.
    public String suggestName(long projectId) {
        return "Sprint " + (sprints.findByProject(projectId).size() + 1);
    }

    public Optional<String> create(long projectId, String name, String goal, LocalDate start, LocalDate end,
                                   String capacity) {
        int points;
        try {
            points = capacity == null || capacity.isBlank() ? 0 : Integer.parseInt(capacity.trim());
        } catch (NumberFormatException e) {
            return Optional.of("Capacity must be a number");
        }
        if (start == null || end == null) {
            return Optional.of("Choose the start and end dates");
        }
        return attempt(() -> sprints.create(projectId, name, goal, start, end, points, session.currentUser()));
    }

    public Optional<String> add(long sprintId, long issueId) {
        return attempt(() -> sprints.addIssue(sprintId, issueId, session.currentUser()));
    }

    public Optional<String> remove(long issueId) {
        return attempt(() -> sprints.removeIssue(issueId, session.currentUser()));
    }

    public Optional<String> start(long sprintId) {
        return attempt(() -> sprints.start(sprintId, session.currentUser()));
    }

    public Optional<String> close(long sprintId) {
        return attempt(() -> sprints.close(sprintId, session.currentUser()));
    }

    private static Optional<String> attempt(Runnable action) {
        try {
            action.run();
            return Optional.empty();
        } catch (ValidationException e) {
            return Optional.of(String.join("\n", e.errors()));
        } catch (FlowTrackException e) {
            return Optional.of(e.getMessage());
        }
    }
}
