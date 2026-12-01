package com.flowtrack.testutil;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueChangeListener;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.TransitionRefusedException;
import com.flowtrack.api.User;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/*
 * Issues kept in a Map, for the tests of Hamza (search) and Yahya (sprints, reports).
 * No database, no permission check, no workflow: every move is allowed unless refuseMovesWith(...) is called.
 * Like the real service it stores and returns copies, and notifies the listeners after each change.
 */
public final class InMemoryIssueService implements IssueService {

    public static final Instant NOW = Instant.parse("2026-11-30T09:00:00Z");

    private final Map<Long, Issue> issues = new LinkedHashMap<>();
    private final List<IssueChangeListener> listeners = new ArrayList<>();
    private final String projectKey;
    private final long initialStateId;
    private List<String> refusal = List.of();
    private long nextId = 1;
    private int nextNumber = 1;

    public InMemoryIssueService() {
        this("FT", 1);
    }

    public InMemoryIssueService(String projectKey, long initialStateId) {
        this.projectKey = projectKey;
        this.initialStateId = initialStateId;
    }

    public InMemoryIssueService refuseMovesWith(String... reasons) {
        refusal = List.of(reasons);
        return this;
    }

    // Puts a ready-made issue in the service (an id and a key are given when missing). No listener is called.
    public Issue add(Issue issue) {
        Issue stored = issue.copy();
        if (stored.getId() == 0) {
            stored.setId(nextId);
        }
        nextId = Math.max(nextId, stored.getId() + 1);
        if (stored.getKey().isEmpty()) {
            stored.setKey(projectKey + "-" + nextNumber++);
        }
        if (stored.getCreatedAt() == null) {
            stored.setCreatedAt(NOW);
            stored.setUpdatedAt(NOW);
        }
        issues.put(stored.getId(), stored);
        return stored.copy();
    }

    @Override
    public Issue create(NewIssueRequest r, User actor) {
        Issue created = add(Issue.builder()
                .projectId(r.projectId()).type(r.type()).title(r.title()).description(r.description())
                .priority(r.priority()).assigneeId(r.assigneeId()).storyPoints(r.storyPoints())
                .componentId(r.componentId()).labels(r.labels())
                .reporterId(actor.id()).stateId(initialStateId)
                .build());
        fire(created);
        return created;
    }

    @Override
    public Issue update(Issue edited, User actor) {
        Issue before = get(edited.getId());
        if (before.getStateId() != edited.getStateId() || !Objects.equals(before.getSprintId(), edited.getSprintId())) {
            throw new IllegalArgumentException("Use moveTo or assignToSprint to change the state or the sprint");
        }
        Issue saved = edited.copy();
        saved.setUpdatedAt(NOW);
        return store(saved);
    }

    @Override
    public Issue moveTo(long issueId, long targetStateId, User actor) {
        Issue issue = get(issueId);
        if (!refusal.isEmpty()) {
            throw new TransitionRefusedException(refusal);
        }
        issue.setStateId(targetStateId);
        issue.setUpdatedAt(NOW);
        return store(issue);
    }

    @Override
    public Issue assignToSprint(long issueId, Long sprintId, User actor) {
        Issue issue = get(issueId);
        issue.setSprintId(sprintId);
        issue.setUpdatedAt(NOW);
        return store(issue);
    }

    @Override
    public void delete(long issueId, User actor) {
        Issue removed = get(issueId);
        issues.remove(issueId);
        fire(removed);
    }

    @Override
    public Optional<Issue> findById(long id) {
        return Optional.ofNullable(issues.get(id)).map(Issue::copy);
    }

    @Override
    public List<Issue> findByIds(List<Long> ids) {
        List<Issue> result = new ArrayList<>();
        for (Long id : ids) {
            findById(id).ifPresent(result::add);
        }
        return result;
    }

    @Override
    public List<Issue> findByProject(long projectId) {
        return issues.values().stream().filter(i -> i.getProjectId() == projectId).map(Issue::copy).toList();
    }

    @Override
    public List<Issue> findBySprint(long sprintId) {
        return issues.values().stream()
                .filter(i -> i.getSprintId() != null && i.getSprintId() == sprintId)
                .map(Issue::copy).toList();
    }

    @Override
    public List<Issue> findBacklog(long projectId) {
        return issues.values().stream()
                .filter(i -> i.getProjectId() == projectId && i.isInBacklog() && !i.isResolved())
                .sorted(Comparator.comparing((Issue i) -> i.getPriority().level()).reversed()
                        .thenComparingLong(Issue::getId))
                .map(Issue::copy).toList();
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
        Issue issue = issues.get(id);
        if (issue == null) {
            throw NotFoundException.of("Issue", id);
        }
        return issue.copy();
    }

    private Issue store(Issue issue) {
        issues.put(issue.getId(), issue.copy());
        fire(issue);
        return issue.copy();
    }

    private void fire(Issue issue) {
        for (IssueChangeListener l : List.copyOf(listeners)) {
            l.onIssueChanged(issue.copy());
        }
    }
}
