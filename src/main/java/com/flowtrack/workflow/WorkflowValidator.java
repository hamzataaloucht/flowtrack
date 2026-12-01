package com.flowtrack.workflow;

import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.Transition;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/*
 * Checks a workflow before it is saved and returns one message per broken rule (empty = valid),
 * so the designer can show everything to fix at once. Guard parameters (rule V10) are already
 * checked when the guards are built by GuardRuleFactory.
 */
public final class WorkflowValidator {

    static final int MAX_NAME = 40;
    static final int MAX_STATE_NAME = 30;

    public List<String> validate(Workflow w) {
        List<String> errors = new ArrayList<>();
        // V1
        String name = w.getName().trim();
        if (name.isEmpty()) {
            errors.add("Workflow name is required");
        } else if (name.length() > MAX_NAME) {
            errors.add("Workflow name is too long (max " + MAX_NAME + ")");
        }
        List<State> states = w.states();
        // V2
        if (states.size() < 2) {
            errors.add("A workflow needs at least 2 states");
        }
        // V3
        Set<String> seen = new HashSet<>();
        for (State s : states) {
            String n = s.name().trim();
            if (n.isEmpty()) {
                errors.add("State names are required");
            } else if (n.length() > MAX_STATE_NAME) {
                errors.add("State name '" + n + "' is too long (max " + MAX_STATE_NAME + ")");
            } else if (!seen.add(n.toLowerCase(Locale.ROOT))) {
                errors.add("Duplicate state name '" + n + "'");
            }
        }
        // V4
        Optional<State> initial = w.initialState();
        if (initial.isEmpty()) {
            errors.add("The workflow needs an initial state");
        } else if (initial.get().isDone()) {
            errors.add("The initial state must not be a DONE state");
        }
        // V5
        if (states.stream().noneMatch(State::isDone)) {
            errors.add("A workflow needs at least one DONE state");
        }
        // V6 and V7
        Set<String> pairs = new HashSet<>();
        for (Transition t : w.transitions()) {
            Optional<State> from = w.state(t.fromStateId());
            Optional<State> to = w.state(t.toStateId());
            if (from.isEmpty() || to.isEmpty()) {
                errors.add("Transition '" + t.name() + "' points to an unknown state");
            } else if (t.fromStateId() == t.toStateId()) {
                errors.add("Transition '" + t.name() + "' goes from a state to itself");
            } else if (!pairs.add(t.fromStateId() + ">" + t.toStateId())) {
                errors.add("Two transitions from '" + from.get().name() + "' to '" + to.get().name() + "'");
            }
        }
        // V8
        if (initial.isPresent()) {
            Set<Long> reached = reachableFrom(w, initial.get().id());
            for (State s : states) {
                if (!reached.contains(s.id())) {
                    errors.add("State '" + s.name() + "' cannot be reached from '" + initial.get().name() + "'");
                }
            }
        }
        // V9
        for (State s : states) {
            if (s.category() != StateCategory.DONE && w.transitionsFrom(s.id()).isEmpty()) {
                errors.add("State '" + s.name() + "' is a dead end");
            }
        }
        return errors;
    }

    // Breadth-first search over the transitions.
    private static Set<Long> reachableFrom(Workflow w, long start) {
        Map<Long, List<Long>> next = new HashMap<>();
        for (Transition t : w.transitions()) {
            next.computeIfAbsent(t.fromStateId(), k -> new ArrayList<>()).add(t.toStateId());
        }
        Set<Long> reached = new HashSet<>();
        Deque<Long> queue = new ArrayDeque<>();
        reached.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            for (long to : next.getOrDefault(queue.poll(), List.of())) {
                if (reached.add(to)) {
                    queue.add(to);
                }
            }
        }
        return reached;
    }
}
