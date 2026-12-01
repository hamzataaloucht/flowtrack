package com.flowtrack.workflow;

import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.Transition;
import java.util.List;

// Shared helpers of the built-in factories: they only describe states and transitions by name.
abstract class BuiltInWorkflowFactory implements WorkflowFactory {

    private Workflow w;
    private long nextStateId;
    private long nextTransitionId;

    @Override
    public final Workflow create() {
        w = new Workflow(0, name(), description(), true);
        nextStateId = -1;
        nextTransitionId = -101;
        build();
        w.setInitialStateId(w.states().get(0).id());
        return w;
    }

    protected abstract String name();

    protected abstract String description();

    // Adds the states (the first one is the initial state) and the transitions.
    protected abstract void build();

    protected void state(String name, StateCategory category) {
        int position = w.states().size();
        w.addState(new State(nextStateId--, 0, name, category, position, 40 + 180.0 * position, 120));
    }

    protected void transition(String from, String to, String name, GuardRule... guards) {
        long fromId = w.stateNamed(from).orElseThrow().id();
        long toId = w.stateNamed(to).orElseThrow().id();
        Transition t = new Transition(nextTransitionId--, 0, fromId, toId, name);
        w.addTransition(t);
        w.setGuards(t.id(), List.of(guards));
    }
}
