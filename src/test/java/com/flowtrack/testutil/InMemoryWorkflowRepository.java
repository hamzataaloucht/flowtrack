package com.flowtrack.testutil;

import com.flowtrack.api.State;
import com.flowtrack.api.Transition;
import com.flowtrack.api.WorkflowSummary;
import com.flowtrack.workflow.Workflow;
import com.flowtrack.workflow.WorkflowRepository;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Workflows kept in a Map, with the same id rules as the database: new states and transitions get real ids on save.
public final class InMemoryWorkflowRepository implements WorkflowRepository {

    private final Map<Long, Workflow> workflows = new LinkedHashMap<>();
    private final Map<Long, Integer> issuesPerState = new HashMap<>();
    private long nextWorkflowId = 1;
    private long nextStateId = 1;
    private long nextTransitionId = 1;

    // Lets a test pretend some issues sit in a state.
    public void setIssueCount(long stateId, int count) {
        issuesPerState.put(stateId, count);
    }

    @Override
    public Optional<Workflow> findById(long workflowId) {
        return Optional.ofNullable(workflows.get(workflowId)).map(Workflow::copy);
    }

    @Override
    public Optional<Workflow> findByStateId(long stateId) {
        return workflows.values().stream().filter(w -> w.state(stateId).isPresent()).findFirst().map(Workflow::copy);
    }

    @Override
    public List<WorkflowSummary> findAll() {
        return workflows.values().stream().map(Workflow::summary)
                .sorted(Comparator.comparing(WorkflowSummary::name)).toList();
    }

    @Override
    public Workflow save(Workflow w) {
        long id = w.getId() > 0 ? w.getId() : nextWorkflowId++;
        Workflow saved = new Workflow(id, w.getName(), w.getDescription(), w.isDefault());
        Map<Long, Long> stateIds = new HashMap<>();
        for (State s : w.states()) {
            long sid = s.id() > 0 ? s.id() : nextStateId++;
            nextStateId = Math.max(nextStateId, sid + 1);
            stateIds.put(s.id(), sid);
            saved.addState(new State(sid, id, s.name(), s.category(), s.position(), s.x(), s.y()));
        }
        for (Transition t : w.transitions()) {
            long tid = t.id() > 0 ? t.id() : nextTransitionId++;
            nextTransitionId = Math.max(nextTransitionId, tid + 1);
            saved.addTransition(new Transition(tid, id, stateIds.get(t.fromStateId()), stateIds.get(t.toStateId()), t.name()));
            saved.setGuards(tid, w.guardsOf(t.id()));
        }
        saved.setInitialStateId(stateIds.getOrDefault(w.getInitialStateId(), 0L));
        workflows.put(id, saved.copy());
        return saved;
    }

    @Override
    public void delete(long workflowId) {
        workflows.remove(workflowId);
    }

    @Override
    public int countIssuesInState(long stateId) {
        return issuesPerState.getOrDefault(stateId, 0);
    }
}
