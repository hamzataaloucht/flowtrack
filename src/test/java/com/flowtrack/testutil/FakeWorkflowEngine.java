package com.flowtrack.testutil;

import com.flowtrack.api.Issue;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.Transition;
import com.flowtrack.api.TransitionCheck;
import com.flowtrack.api.User;
import com.flowtrack.api.WorkflowEngine;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/*
 * A workflow engine for the other parts' tests: one workflow (id 1) with the given states,
 * where every move is allowed unless the test says otherwise.
 *
 *   FakeWorkflowEngine engine = FakeWorkflowEngine.withStates("To Do", "In Progress", "Done");
 *   engine.refuseMovesTo(engine.stateId("Done"), "Needs 1 approved review (has 0)");
 */
public final class FakeWorkflowEngine implements WorkflowEngine {

    public static final long WORKFLOW_ID = 1;

    private final List<State> states = new ArrayList<>();
    private final Map<Long, List<String>> refusedTargets = new HashMap<>();
    private List<String> refuseEverything = List.of();
    private int checks;

    private FakeWorkflowEngine() {
    }

    // State ids are 1, 2, 3...; the first is TODO, the last DONE, the others IN_PROGRESS.
    public static FakeWorkflowEngine withStates(String... names) {
        FakeWorkflowEngine engine = new FakeWorkflowEngine();
        for (int i = 0; i < names.length; i++) {
            StateCategory category = i == 0 ? StateCategory.TODO
                    : i == names.length - 1 ? StateCategory.DONE : StateCategory.IN_PROGRESS;
            engine.states.add(new State(i + 1, WORKFLOW_ID, names[i], category, i));
        }
        return engine;
    }

    public long stateId(String name) {
        return states.stream().filter(s -> s.name().equals(name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No state " + name)).id();
    }

    public FakeWorkflowEngine refuseAll(String... reasons) {
        refuseEverything = List.of(reasons);
        return this;
    }

    public FakeWorkflowEngine refuseMovesTo(long stateId, String... reasons) {
        refusedTargets.put(stateId, List.of(reasons));
        return this;
    }

    public FakeWorkflowEngine allowAll() {
        refuseEverything = List.of();
        refusedTargets.clear();
        return this;
    }

    // How many times check() was called, e.g. to prove the board asked before moving.
    public int checkCount() {
        return checks;
    }

    @Override
    public State initialState(long workflowId) {
        return states.get(0);
    }

    @Override
    public List<State> states(long workflowId) {
        return List.copyOf(states);
    }

    @Override
    public State state(long stateId) {
        return states.stream().filter(s -> s.id() == stateId).findFirst()
                .orElseThrow(() -> NotFoundException.of("State", stateId));
    }

    // One transition to every other state that is not refused; transition id = 100 * from + to.
    @Override
    public List<Transition> availableTransitions(Issue issue, User actor) {
        List<Transition> result = new ArrayList<>();
        for (State target : states) {
            if (target.id() != issue.getStateId() && reasonsFor(target.id()).isEmpty()) {
                result.add(new Transition(100 * issue.getStateId() + target.id(), WORKFLOW_ID,
                        issue.getStateId(), target.id(), "To " + target.name()));
            }
        }
        return result;
    }

    @Override
    public TransitionCheck check(Issue issue, long targetStateId, User actor) {
        checks++;
        State target = state(targetStateId);
        if (target.id() == issue.getStateId()) {
            return TransitionCheck.refused("Issue is already in '" + target.name() + "'");
        }
        List<String> reasons = reasonsFor(targetStateId);
        return reasons.isEmpty() ? TransitionCheck.ok() : TransitionCheck.refused(reasons);
    }

    private List<String> reasonsFor(long targetStateId) {
        if (!refuseEverything.isEmpty()) {
            return refuseEverything;
        }
        return refusedTargets.getOrDefault(targetStateId, List.of());
    }
}
