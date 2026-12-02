package com.flowtrack.workflow.designer;

import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.Transition;
import com.flowtrack.workflow.GuardRule;
import com.flowtrack.workflow.Workflow;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

// The actions of the designer. New states and transitions get temporary negative ids until the workflow is saved.
public final class Commands {

    private Commands() {
    }

    public static DesignerCommand addState(long tempId, String name, StateCategory category, double x, double y) {
        return command("Add state '" + name + "'", w ->
                w.addState(new State(tempId, w.getId(), name, category, w.states().size(), x, y)));
    }

    public static DesignerCommand renameState(long stateId, String newName) {
        return command("Rename state to '" + newName + "'", w -> {
            State s = w.state(stateId).orElseThrow();
            replace(w, s, new State(s.id(), s.workflowId(), newName, s.category(), s.position(), s.x(), s.y()));
        });
    }

    public static DesignerCommand moveState(long stateId, double x, double y) {
        return command("Move state", w -> {
            State s = w.state(stateId).orElseThrow();
            replace(w, s, new State(s.id(), s.workflowId(), s.name(), s.category(), s.position(), x, y));
        });
    }

    public static DesignerCommand removeState(long stateId) {
        return command("Remove state", w -> w.removeState(stateId));
    }

    public static DesignerCommand addTransition(long tempId, long from, long to, String name) {
        return command("Add transition '" + name + "'", w -> w.addTransition(new Transition(tempId, w.getId(), from, to, name)));
    }

    public static DesignerCommand removeTransition(long transitionId) {
        return command("Remove transition", w -> w.removeTransition(transitionId));
    }

    public static DesignerCommand setGuards(long transitionId, List<GuardRule> guards) {
        return command("Change rules", w -> w.setGuards(transitionId, guards));
    }

    public static DesignerCommand setInitialState(long stateId) {
        return command("Set initial state", w -> w.setInitialStateId(stateId));
    }

    // Workflow.removeState also removes the state's transitions, so we put them back with their rules.
    private static void replace(Workflow w, State old, State updated) {
        List<Transition> linked = new ArrayList<>();
        for (Transition t : w.transitions()) {
            if (t.fromStateId() == old.id() || t.toStateId() == old.id()) {
                linked.add(t);
            }
        }
        List<List<GuardRule>> guards = new ArrayList<>();
        linked.forEach(t -> guards.add(w.guardsOf(t.id())));
        boolean initial = w.getInitialStateId() == old.id();
        w.removeState(old.id());
        w.addState(updated);
        for (int i = 0; i < linked.size(); i++) {
            w.addTransition(linked.get(i));
            w.setGuards(linked.get(i).id(), guards.get(i));
        }
        if (initial) {
            w.setInitialStateId(updated.id());
        }
    }

    private static DesignerCommand command(String label, Consumer<Workflow> action) {
        return new DesignerCommand() {
            @Override
            public void execute(Workflow workflow) {
                action.accept(workflow);
            }

            @Override
            public String label() {
                return label;
            }
        };
    }
}
