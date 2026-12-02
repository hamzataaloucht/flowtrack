package com.flowtrack.workflow;

import com.flowtrack.api.Action;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.Permissions;
import com.flowtrack.api.State;
import com.flowtrack.api.Transition;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.api.WorkflowCatalog;
import com.flowtrack.api.WorkflowSummary;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongToIntFunction;

/*
 * Everything the workflow designer does: install the built-in workflows, save, copy and delete.
 * Also the WorkflowCatalog the "new project" form uses.
 */
public final class WorkflowService implements WorkflowCatalog {

    private final WorkflowRepository workflows;
    private final WorkflowValidator validator;
    private final LongToIntFunction projectsUsing;

    // projectsUsing: how many projects use a workflow (a workflow in use cannot be deleted).
    public WorkflowService(WorkflowRepository workflows, WorkflowValidator validator, LongToIntFunction projectsUsing) {
        this.workflows = workflows;
        this.validator = validator;
        this.projectsUsing = projectsUsing;
    }

    // On a fresh database: saves every built-in workflow. Returns how many were installed.
    public int installDefaults() {
        if (!workflows.findAll().isEmpty()) {
            return 0;
        }
        List<WorkflowFactory> factories = DefaultWorkflows.factories();
        factories.forEach(f -> workflows.save(f.create()));
        return factories.size();
    }

    public Workflow get(long workflowId) {
        return workflows.findById(workflowId).orElseThrow(() -> NotFoundException.of("Workflow", workflowId));
    }

    public Workflow save(Workflow w, User actor) {
        Permissions.require(actor, Action.MANAGE_WORKFLOWS);
        List<String> errors = new ArrayList<>(validator.validate(w));
        if (w.getId() > 0) {
            for (State old : get(w.getId()).states()) {
                int count = workflows.countIssuesInState(old.id());
                if (w.state(old.id()).isEmpty() && count > 0) {
                    errors.add("State '" + old.name() + "' still has " + count + (count == 1 ? " issue" : " issues"));
                }
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return workflows.save(w);
    }

    // A copy is never a built-in workflow; its states and transitions get new ids.
    public Workflow copy(long workflowId, String newName, User actor) {
        Workflow original = get(workflowId);
        Workflow copy = new Workflow(0, newName, original.getDescription(), false);
        Map<Long, Long> ids = new HashMap<>();
        long next = -1;
        for (State s : original.states()) {
            ids.put(s.id(), next);
            copy.addState(new State(next--, 0, s.name(), s.category(), s.position(), s.x(), s.y()));
        }
        long nextTransition = -1;
        for (Transition t : original.transitions()) {
            Transition nt = new Transition(nextTransition--, 0, ids.get(t.fromStateId()), ids.get(t.toStateId()), t.name());
            copy.addTransition(nt);
            copy.setGuards(nt.id(), original.guardsOf(t.id()));
        }
        copy.setInitialStateId(ids.getOrDefault(original.getInitialStateId(), 0L));
        return save(copy, actor);
    }

    public void delete(long workflowId, User actor) {
        Permissions.require(actor, Action.MANAGE_WORKFLOWS);
        Workflow w = get(workflowId);
        if (w.isDefault()) {
            throw new ValidationException("Built-in workflow '" + w.getName() + "' cannot be deleted");
        }
        int used = projectsUsing.applyAsInt(workflowId);
        if (used > 0) {
            throw new ValidationException("'" + w.getName() + "' is used by " + used + (used == 1 ? " project" : " projects"));
        }
        workflows.delete(workflowId);
    }

    @Override
    public List<WorkflowSummary> all() {
        return workflows.findAll();
    }

    @Override
    public long defaultWorkflowId() {
        return all().stream().filter(w -> w.name().equals(ScrumWorkflowFactory.NAME)).findFirst()
                .or(() -> all().stream().findFirst())
                .orElseThrow(() -> new NotFoundException("No workflow installed"))
                .id();
    }
}
