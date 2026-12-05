package com.flowtrack.workflow;

import com.flowtrack.api.State;
import com.flowtrack.api.Transition;
import java.util.List;
import java.util.stream.Collectors;

/*
 * Writes a workflow as a PlantUML state diagram, e.g. to paste it in the report or a wiki.
 * Each transition shows its name and, between brackets, the rules it must pass.
 */
public final class WorkflowPlantUml {

    private WorkflowPlantUml() {
    }

    public static String of(Workflow w) {
        StringBuilder uml = new StringBuilder("@startuml\n");
        uml.append("title ").append(clean(w.getName())).append('\n');
        for (State s : w.states()) {
            uml.append("state \"").append(clean(s.name())).append("\" as ").append(alias(s.id())).append('\n');
        }
        w.initialState().ifPresent(s -> uml.append("[*] --> ").append(alias(s.id())).append('\n'));
        for (Transition t : w.transitions()) {
            uml.append(alias(t.fromStateId())).append(" --> ").append(alias(t.toStateId()))
                    .append(" : ").append(clean(t.name()));
            List<GuardRule> guards = w.guardsOf(t.id());
            if (!guards.isEmpty()) {
                uml.append("\\n[").append(guards.stream().map(g -> clean(g.describe())).collect(Collectors.joining("; ")))
                        .append(']');
            }
            uml.append('\n');
        }
        for (State s : w.states()) {
            if (s.isDone()) {
                uml.append(alias(s.id())).append(" --> [*]\n");
            }
        }
        return uml.append("@enduml\n").toString();
    }

    // PlantUML names cannot start with '-': unsaved states (negative ids) become n1, n2...
    static String alias(long stateId) {
        return stateId < 0 ? "n" + -stateId : "s" + stateId;
    }

    // Quotes and line breaks would break the diagram.
    static String clean(String text) {
        return text.replace('"', '\'').replace('\n', ' ').replace('\r', ' ');
    }
}
