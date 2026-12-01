package com.flowtrack.workflow;

import com.flowtrack.api.Issue;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.State;
import com.flowtrack.api.Transition;
import com.flowtrack.api.TransitionCheck;
import com.flowtrack.api.User;
import com.flowtrack.api.WorkflowEngine;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.LongFunction;

/*
 * The real engine: "may this user move this issue to that state, and if not, why?".
 * It never saves anything. The guards are evaluated without knowing their kind (Strategy pattern),
 * and every failing guard gives a reason, so the user sees everything to fix at once.
 */
public final class DefaultWorkflowEngine implements WorkflowEngine {

    private final WorkflowRepository workflows;
    private final ReviewRepository reviews;
    private final LongFunction<String> userNames;

    public DefaultWorkflowEngine(WorkflowRepository workflows, ReviewRepository reviews, LongFunction<String> userNames) {
        this.workflows = workflows;
        this.reviews = reviews;
        this.userNames = userNames;
    }

    @Override
    public State initialState(long workflowId) {
        return workflow(workflowId).initialState()
                .orElseThrow(() -> new NotFoundException("Workflow " + workflowId + " has no initial state"));
    }

    @Override
    public List<State> states(long workflowId) {
        return workflow(workflowId).states();
    }

    @Override
    public State state(long stateId) {
        return workflowOfState(stateId).state(stateId).orElseThrow();
    }

    @Override
    public List<Transition> availableTransitions(Issue issue, User actor) {
        Workflow w = workflowOfState(issue.getStateId());
        List<Review> issueReviews = reviews.findByIssue(issue.getId());
        List<Transition> result = new ArrayList<>();
        for (Transition t : w.transitionsFrom(issue.getStateId())) {
            if (failures(w, t, issue, actor, issueReviews).isEmpty()) {
                result.add(t);
            }
        }
        return result;
    }

    @Override
    public TransitionCheck check(Issue issue, long targetStateId, User actor) {
        Workflow w = workflowOfState(issue.getStateId());
        State current = w.state(issue.getStateId()).orElseThrow();
        if (targetStateId == current.id()) {
            return TransitionCheck.refused("Issue is already in '" + current.name() + "'");
        }
        Optional<State> target = w.state(targetStateId);
        if (target.isEmpty()) {
            return TransitionCheck.refused("State " + targetStateId + " is not part of workflow '" + w.getName() + "'");
        }
        Optional<Transition> transition = w.transitionBetween(current.id(), targetStateId);
        if (transition.isEmpty()) {
            return TransitionCheck.refused("No transition from '" + current.name() + "' to '" + target.get().name() + "'");
        }
        List<String> failed = failures(w, transition.get(), issue, actor, reviews.findByIssue(issue.getId()));
        return failed.isEmpty() ? TransitionCheck.ok() : TransitionCheck.refused(failed);
    }

    // Every guard is evaluated, in order; we never stop at the first failure.
    private List<String> failures(Workflow w, Transition t, Issue issue, User actor, List<Review> issueReviews) {
        GuardContext ctx = new GuardContext(issue, actor, t, issueReviews, userNames);
        List<String> messages = new ArrayList<>();
        for (GuardRule guard : w.guardsOf(t.id())) {
            GuardResult r = guard.evaluate(ctx);
            if (!r.passed()) {
                messages.add(r.message());
            }
        }
        return messages;
    }

    private Workflow workflow(long workflowId) {
        return workflows.findById(workflowId).orElseThrow(() -> NotFoundException.of("Workflow", workflowId));
    }

    private Workflow workflowOfState(long stateId) {
        return workflows.findByStateId(stateId).orElseThrow(() -> NotFoundException.of("State", stateId));
    }
}
