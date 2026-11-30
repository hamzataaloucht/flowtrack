package com.flowtrack.api;

import java.util.List;

// Decides whether an issue may move to another state. It never saves anything.
public interface WorkflowEngine {

    // Where new issues of this workflow start.
    State initialState(long workflowId);

    // The states of the workflow ordered by position, i.e. the columns of the board.
    List<State> states(long workflowId);

    // Throws NotFoundException when the state does not exist.
    State state(long stateId);

    // Transitions leaving the issue's current state whose rules all pass right now (the "Move to..." menu).
    List<Transition> availableTransitions(Issue issue, User actor);

    // The full check: same state, other workflow, missing transition, then every guard rule.
    TransitionCheck check(Issue issue, long targetStateId, User actor);
}
