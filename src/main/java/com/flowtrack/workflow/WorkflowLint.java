package com.flowtrack.workflow;

import com.flowtrack.api.State;
import com.flowtrack.api.Transition;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/*
 * Warnings shown in the designer while you draw: things that are allowed (the workflow can be saved)
 * but are probably mistakes, like a column nobody can reach or a column issues can never leave.
 */
public final class WorkflowLint {

    private WorkflowLint() {
    }

    public static List<String> warnings(Workflow w) {
        List<String> warnings = new ArrayList<>();
        if (w.states().isEmpty()) {
            return List.of("The workflow has no state");
        }
        Optional<State> initial = w.initialState();
        if (initial.isEmpty()) {
            warnings.add("No initial state: new issues have nowhere to start");
        }
        if (w.states().stream().noneMatch(State::isDone)) {
            warnings.add("No Done state: issues can never be resolved");
        }
        if (initial.isPresent()) {
            Set<Long> reached = reachableFrom(w, initial.get().id());
            for (State s : w.states()) {
                if (!reached.contains(s.id())) {
                    warnings.add("'" + s.name() + "' cannot be reached from '" + initial.get().name() + "'");
                }
            }
        }
        for (State s : w.states()) {
            boolean hasWayOut = w.transitions().stream().anyMatch(t -> t.fromStateId() == s.id());
            if (!s.isDone() && !hasWayOut) {
                warnings.add("Issues in '" + s.name() + "' can never leave it");
            }
        }
        return warnings;
    }

    // Breadth-first search over the transitions.
    static Set<Long> reachableFrom(Workflow w, long start) {
        Set<Long> seen = new HashSet<>();
        Deque<Long> todo = new ArrayDeque<>();
        todo.add(start);
        seen.add(start);
        while (!todo.isEmpty()) {
            long current = todo.poll();
            for (Transition t : w.transitions()) {
                if (t.fromStateId() == current && seen.add(t.toStateId())) {
                    todo.add(t.toStateId());
                }
            }
        }
        return seen;
    }
}
