package com.flowtrack.workflow;

import com.flowtrack.api.State;
import com.flowtrack.api.Transition;
import com.flowtrack.api.WorkflowSummary;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/*
 * A whole workflow: its states (the board columns), its transitions (allowed moves)
 * and the guards of each transition. Mutable so the designer can edit it; copy() is deep.
 */
public class Workflow {

    private long id;
    private String name;
    private String description;
    private boolean isDefault;
    private long initialStateId;
    private final List<State> states = new ArrayList<>();
    private final List<Transition> transitions = new ArrayList<>();
    private final Map<Long, List<GuardRule>> guards = new HashMap<>();

    public Workflow(long id, String name, String description, boolean isDefault) {
        this.id = id;
        this.name = Objects.requireNonNull(name, "name");
        this.description = description == null ? "" : description;
        this.isDefault = isDefault;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = Objects.requireNonNull(name, "name"); }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description == null ? "" : description; }
    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean isDefault) { this.isDefault = isDefault; }
    public long getInitialStateId() { return initialStateId; }
    public void setInitialStateId(long initialStateId) { this.initialStateId = initialStateId; }

    public Optional<State> initialState() {
        return state(initialStateId);
    }

    // Ordered by position: the board shows them from left to right.
    public List<State> states() {
        List<State> sorted = new ArrayList<>(states);
        sorted.sort(Comparator.comparingInt(State::position));
        return sorted;
    }

    public List<Transition> transitions() {
        return List.copyOf(transitions);
    }

    public Optional<State> state(long stateId) {
        return states.stream().filter(s -> s.id() == stateId).findFirst();
    }

    public Optional<State> stateNamed(String stateName) {
        return states.stream().filter(s -> s.name().equalsIgnoreCase(stateName)).findFirst();
    }

    public List<Transition> transitionsFrom(long stateId) {
        return transitions.stream().filter(t -> t.fromStateId() == stateId).toList();
    }

    public Optional<Transition> transitionBetween(long fromStateId, long toStateId) {
        return transitions.stream().filter(t -> t.connects(fromStateId, toStateId)).findFirst();
    }

    // Guards in the order they are evaluated; empty when the transition has none.
    public List<GuardRule> guardsOf(long transitionId) {
        return List.copyOf(guards.getOrDefault(transitionId, List.of()));
    }

    public void setGuards(long transitionId, List<GuardRule> rules) {
        if (transitions.stream().noneMatch(t -> t.id() == transitionId)) {
            throw new IllegalArgumentException("No transition " + transitionId + " in workflow '" + name + "'");
        }
        guards.put(transitionId, new ArrayList<>(rules));
    }

    public void addState(State state) {
        if (state(state.id()).isPresent()) {
            throw new IllegalArgumentException("State " + state.id() + " is already in workflow '" + name + "'");
        }
        states.add(state);
    }

    // Also removes the transitions going to or from it (and their guards).
    public void removeState(long stateId) {
        states.removeIf(s -> s.id() == stateId);
        List<Transition> linked = transitions.stream()
                .filter(t -> t.fromStateId() == stateId || t.toStateId() == stateId)
                .toList();
        linked.forEach(t -> removeTransition(t.id()));
        if (initialStateId == stateId) {
            initialStateId = 0;
        }
    }

    public void addTransition(Transition transition) {
        if (transitions.stream().anyMatch(t -> t.id() == transition.id())) {
            throw new IllegalArgumentException("Transition " + transition.id() + " is already in workflow '" + name + "'");
        }
        transitions.add(transition);
    }

    public void removeTransition(long transitionId) {
        transitions.removeIf(t -> t.id() == transitionId);
        guards.remove(transitionId);
    }

    public WorkflowSummary summary() {
        return new WorkflowSummary(id, name, isDefault);
    }

    // Deep copy: the designer edits a copy and only saves it when the user clicks Save.
    // States, transitions and guards are immutable, so copying the lists is enough.
    public Workflow copy() {
        Workflow c = new Workflow(id, name, description, isDefault);
        c.initialStateId = initialStateId;
        c.states.addAll(states);
        c.transitions.addAll(transitions);
        guards.forEach((transitionId, rules) -> c.guards.put(transitionId, new ArrayList<>(rules)));
        return c;
    }
}
