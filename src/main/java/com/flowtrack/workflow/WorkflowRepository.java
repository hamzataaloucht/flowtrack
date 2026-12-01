package com.flowtrack.workflow;

import com.flowtrack.api.WorkflowSummary;
import java.util.List;
import java.util.Optional;

// Where workflows are kept. The engine only reads; the workflow service also saves and deletes.
public interface WorkflowRepository {

    Optional<Workflow> findById(long workflowId);

    // The workflow that owns this state (used to check a move from the issue's current state).
    Optional<Workflow> findByStateId(long stateId);

    // Sorted by name.
    List<WorkflowSummary> findAll();

    // Saves states, transitions and guards in one go and returns the workflow with its real ids.
    Workflow save(Workflow workflow);

    void delete(long workflowId);

    int countIssuesInState(long stateId);
}
