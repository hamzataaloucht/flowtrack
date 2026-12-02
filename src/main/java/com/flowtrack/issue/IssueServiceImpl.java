package com.flowtrack.issue;

import com.flowtrack.api.Action;
import com.flowtrack.api.HistoryEntry;
import com.flowtrack.api.HistoryField;
import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueChangeListener;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.Permissions;
import com.flowtrack.api.Project;
import com.flowtrack.api.State;
import com.flowtrack.api.TransitionCheck;
import com.flowtrack.api.TransitionRefusedException;
import com.flowtrack.api.User;
import com.flowtrack.api.WorkflowEngine;
import com.flowtrack.db.Database;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/*
 * The only door to change an issue. Each change and its history rows are written in ONE transaction,
 * so the history never lies. Listeners (board, sprint planning, search results) are told after the commit.
 */
public final class IssueServiceImpl implements IssueService {

    private final Database db;
    private final IssueRepository issues;
    private final ProjectRepository projects;
    private final HistoryRepository history;
    private final WorkflowEngine engine;
    private final IssueValidator validator;
    private final Clock clock;
    private final List<IssueChangeListener> listeners = new CopyOnWriteArrayList<>();

    public IssueServiceImpl(Database db, IssueRepository issues, ProjectRepository projects, HistoryRepository history,
                            WorkflowEngine engine, IssueValidator validator, Clock clock) {
        this.db = db;
        this.issues = issues;
        this.projects = projects;
        this.history = history;
        this.engine = engine;
        this.validator = validator;
        this.clock = clock;
    }

    @Override
    public Issue create(NewIssueRequest req, User actor) {
        Permissions.require(actor, Action.CREATE_ISSUE);
        validator.requireValid(req);
        Project project = db.withConnection(c -> projects.findById(c, req.projectId()))
                .orElseThrow(() -> NotFoundException.of("Project", req.projectId()));
        State initial = engine.initialState(project.workflowId());
        Instant now = clock.instant();
        Issue saved = db.inTransaction(c -> {
            int number = projects.nextIssueNumber(c, project.id());
            Issue issue = Issue.builder().projectId(project.id()).key(project.issueKey(number)).type(req.type())
                    .title(req.title().trim()).description(req.description()).priority(req.priority())
                    .assigneeId(req.assigneeId()).storyPoints(req.storyPoints()).componentId(req.componentId())
                    .labels(req.labels()).stateId(initial.id()).reporterId(actor.id())
                    .createdAt(now).updatedAt(now).build();
            Issue inserted = issues.insert(c, issue);
            history.insert(c, new HistoryEntry(0, inserted.getId(), actor.id(), HistoryField.CREATED, null, null, now));
            return inserted;
        });
        fire(saved);
        return saved;
    }

    @Override
    public Issue update(Issue edited, User actor) {
        Issue before = get(edited.getId());
        if (!Permissions.can(actor, Action.EDIT_ISSUE) && before.getReporterId() != actor.id()) {
            throw new PermissionDeniedException(Action.EDIT_ISSUE, "Only the reporter or a developer can edit " + before.getKey());
        }
        if (edited.getStateId() != before.getStateId() || !Objects.equals(edited.getSprintId(), before.getSprintId())) {
            throw new IllegalArgumentException("Use moveTo or assignToSprint to change the state or the sprint");
        }
        validator.requireValid(edited);
        // The fields nobody may change through the form stay as they were.
        Issue after = edited.copy();
        after.setProjectId(before.getProjectId());
        after.setKey(before.getKey());
        after.setReporterId(before.getReporterId());
        after.setCreatedAt(before.getCreatedAt());
        after.setResolvedAt(before.getResolvedAt());
        List<FieldChange> changes = IssueDiff.diff(before, after);
        if (changes.isEmpty()) {
            return before;
        }
        Instant now = clock.instant();
        after.setUpdatedAt(now);
        save(after, changes, actor, now);
        fire(after);
        return after.copy();
    }

    @Override
    public Issue moveTo(long issueId, long targetStateId, User actor) {
        Permissions.require(actor, Action.MOVE_ISSUE);
        Issue before = get(issueId);
        TransitionCheck check = engine.check(before, targetStateId, actor);
        if (!check.allowed()) {
            throw new TransitionRefusedException(check.reasons());
        }
        State target = engine.state(targetStateId);
        Instant now = clock.instant();
        Issue after = before.copy();
        after.setStateId(targetStateId);
        after.setUpdatedAt(now);
        // Entering a DONE state resolves the issue; leaving it (reopen) clears the date.
        after.setResolvedAt(target.isDone() ? now : null);
        save(after, List.of(new FieldChange(HistoryField.STATE, String.valueOf(before.getStateId()),
                String.valueOf(targetStateId))), actor, now);
        fire(after);
        return after.copy();
    }

    @Override
    public Issue assignToSprint(long issueId, Long sprintId, User actor) {
        Permissions.require(actor, Action.PLAN_SPRINT);
        Issue before = get(issueId);
        if (Objects.equals(before.getSprintId(), sprintId)) {
            return before;
        }
        Instant now = clock.instant();
        Issue after = before.copy();
        after.setSprintId(sprintId);
        after.setUpdatedAt(now);
        save(after, List.of(new FieldChange(HistoryField.SPRINT, text(before.getSprintId()), text(sprintId))), actor, now);
        fire(after);
        return after.copy();
    }

    @Override
    public void delete(long issueId, User actor) {
        Permissions.require(actor, Action.DELETE_ISSUE);
        Issue before = get(issueId);
        db.inTransaction(c -> {
            issues.delete(c, issueId);
            return null;
        });
        fire(before);
    }

    @Override
    public Optional<Issue> findById(long id) {
        return db.withConnection(c -> issues.findById(c, id));
    }

    @Override
    public List<Issue> findByIds(List<Long> ids) {
        return db.withConnection(c -> issues.findByIds(c, ids));
    }

    @Override
    public List<Issue> findByProject(long projectId) {
        return db.withConnection(c -> issues.findByProject(c, projectId));
    }

    @Override
    public List<Issue> findBySprint(long sprintId) {
        return db.withConnection(c -> issues.findBySprint(c, sprintId));
    }

    @Override
    public List<Issue> findBacklog(long projectId) {
        return db.withConnection(c -> issues.findBacklog(c, projectId));
    }

    @Override
    public void addListener(IssueChangeListener listener) {
        listeners.add(listener);
    }

    @Override
    public void removeListener(IssueChangeListener listener) {
        listeners.remove(listener);
    }

    private Issue get(long id) {
        return findById(id).orElseThrow(() -> NotFoundException.of("Issue", id));
    }

    // The issue and one history row per change, with the same time, in one transaction.
    private void save(Issue issue, List<FieldChange> changes, User actor, Instant now) {
        db.inTransaction(c -> {
            issues.update(c, issue);
            record(c, issue.getId(), actor.id(), changes, now);
            return null;
        });
    }

    private void record(Connection c, long issueId, long userId, List<FieldChange> changes, Instant at) throws SQLException {
        for (FieldChange change : changes) {
            history.insert(c, change.toEntry(issueId, userId, at));
        }
    }

    private void fire(Issue issue) {
        for (IssueChangeListener l : listeners) {
            l.onIssueChanged(issue.copy());
        }
    }

    private static String text(Long id) {
        return id == null ? null : id.toString();
    }
}
