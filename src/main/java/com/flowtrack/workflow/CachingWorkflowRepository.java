package com.flowtrack.workflow;

import com.flowtrack.api.WorkflowSummary;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/*
 * Proxy pattern: same interface as the real repository, placed in front of it.
 * The engine asks for the same workflow at every drag on the board; the proxy answers from memory
 * and only goes to the database the first time or after a save or a delete.
 * Callers always get a copy, so nobody can change what is in the cache.
 */
public final class CachingWorkflowRepository implements WorkflowRepository {

    private final WorkflowRepository real;
    private final Map<Long, Workflow> byId = new HashMap<>();
    private final Map<Long, Long> workflowOfState = new HashMap<>();

    public CachingWorkflowRepository(WorkflowRepository real) {
        this.real = real;
    }

    @Override
    public synchronized Optional<Workflow> findById(long workflowId) {
        Workflow cached = byId.get(workflowId);
        if (cached == null) {
            Optional<Workflow> loaded = real.findById(workflowId);
            loaded.ifPresent(this::remember);
            return loaded;
        }
        return Optional.of(cached.copy());
    }

    @Override
    public synchronized Optional<Workflow> findByStateId(long stateId) {
        Long workflowId = workflowOfState.get(stateId);
        if (workflowId != null) {
            return findById(workflowId);
        }
        Optional<Workflow> loaded = real.findByStateId(stateId);
        loaded.ifPresent(this::remember);
        return loaded;
    }

    @Override
    public List<WorkflowSummary> findAll() {
        return real.findAll();
    }

    @Override
    public synchronized Workflow save(Workflow workflow) {
        forget(workflow.getId());
        Workflow saved = real.save(workflow);
        remember(saved);
        return saved.copy();
    }

    @Override
    public synchronized void delete(long workflowId) {
        forget(workflowId);
        real.delete(workflowId);
    }

    @Override
    public int countIssuesInState(long stateId) {
        return real.countIssuesInState(stateId);
    }

    private void remember(Workflow w) {
        byId.put(w.getId(), w.copy());
        w.states().forEach(s -> workflowOfState.put(s.id(), w.getId()));
    }

    private void forget(long workflowId) {
        byId.remove(workflowId);
        workflowOfState.values().removeIf(id -> id == workflowId);
    }
}
