package com.flowtrack.sprint;

import com.flowtrack.api.Action;
import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.Permissions;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintService;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.db.Database;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/*
 * Sprint planning: create, edit, start and close sprints, and choose their issues.
 * What is allowed at each step is decided by the sprint's state object (State pattern).
 */
public final class SprintServiceImpl implements SprintService {

    private final Database db;
    private final SprintRepository sprints;
    private final IssueService issues;
    private final SprintValidator validator;
    private final Clock clock;

    public SprintServiceImpl(Database db, SprintRepository sprints, IssueService issues, SprintValidator validator, Clock clock) {
        this.db = db;
        this.sprints = sprints;
        this.issues = issues;
        this.validator = validator;
        this.clock = clock;
    }

    @Override
    public Optional<Sprint> findById(long id) {
        return db.withConnection(c -> sprints.findById(c, id));
    }

    @Override
    public List<Sprint> findByProject(long projectId) {
        return db.withConnection(c -> sprints.findByProject(c, projectId));
    }

    @Override
    public Optional<Sprint> activeSprint(long projectId) {
        return findByProject(projectId).stream().filter(s -> s.status() == SprintStatus.ACTIVE).findFirst();
    }

    public Sprint create(long projectId, String name, String goal, LocalDate start, LocalDate end, int capacity, User actor) {
        Permissions.require(actor, Action.PLAN_SPRINT);
        Sprint candidate = new Sprint(0, projectId, name == null ? "" : name.trim(), goal, start, end, capacity, null,
                SprintStatus.PLANNED);
        check(candidate);
        return db.inTransaction(c -> sprints.insert(c, candidate));
    }

    // Name, goal, dates and capacity; only while the sprint is planned.
    public Sprint edit(Sprint changed, User actor) {
        Permissions.require(actor, Action.PLAN_SPRINT);
        Sprint current = get(changed.id());
        if (!SprintState.of(current.status()).canEdit()) {
            throw new ValidationException("Only a planned sprint can be edited");
        }
        Sprint edited = new Sprint(current.id(), current.projectId(), changed.name().trim(), changed.goal(), changed.startDate(),
                changed.endDate(), changed.capacityPoints(), null, SprintStatus.PLANNED);
        check(edited);
        save(edited);
        return edited;
    }

    // The points of the sprint's issues at this moment become its commitment (used by the velocity report).
    public Sprint start(long sprintId, User actor) {
        Permissions.require(actor, Action.PLAN_SPRINT);
        Sprint s = get(sprintId);
        Optional<Sprint> active = activeSprint(s.projectId());
        if (active.isPresent() && active.get().id() != s.id()) {
            throw new ValidationException("Close '" + active.get().name() + "' before starting another sprint");
        }
        int committed = issues.findBySprint(sprintId).stream().mapToInt(SprintServiceImpl::points).sum();
        Sprint started = SprintState.of(s.status()).start(s, committed);
        save(started);
        return started;
    }

    // Unfinished issues go back to the backlog; finished ones stay in the sprint for the reports.
    public Sprint close(long sprintId, User actor) {
        Permissions.require(actor, Action.PLAN_SPRINT);
        Sprint s = get(sprintId);
        Sprint closed = SprintState.of(s.status()).close(s);
        save(closed);
        for (Issue i : issues.findBySprint(sprintId)) {
            if (!i.isResolved()) {
                issues.assignToSprint(i.getId(), null, actor);
            }
        }
        return closed;
    }

    public Issue addIssue(long sprintId, long issueId, User actor) {
        Sprint s = get(sprintId);
        if (!SprintState.of(s.status()).canChangeIssues()) {
            throw new ValidationException("'" + s.name() + "' is closed");
        }
        return issues.assignToSprint(issueId, sprintId, actor);
    }

    public Issue removeIssue(long issueId, User actor) {
        return issues.assignToSprint(issueId, null, actor);
    }

    private void check(Sprint candidate) {
        List<String> errors = validator.validate(candidate, findByProject(candidate.projectId()));
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private void save(Sprint s) {
        db.inTransaction(c -> {
            sprints.update(c, s, clock.instant());
            return null;
        });
    }

    private Sprint get(long id) {
        return findById(id).orElseThrow(() -> NotFoundException.of("Sprint", id));
    }

    static int points(Issue i) {
        return i.getStoryPoints() == null ? 0 : i.getStoryPoints();
    }
}
