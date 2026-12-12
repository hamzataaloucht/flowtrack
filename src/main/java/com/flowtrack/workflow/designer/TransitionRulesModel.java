package com.flowtrack.workflow.designer;

import com.flowtrack.api.Role;
import com.flowtrack.workflow.ApprovedReviewGuard;
import com.flowtrack.workflow.AssigneeOnlyGuard;
import com.flowtrack.workflow.GuardRule;
import com.flowtrack.workflow.IssueField;
import com.flowtrack.workflow.RequiredFieldGuard;
import com.flowtrack.workflow.RequiredRoleGuard;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/*
 * The "Edit rules" dialog of a transition, without JavaFX: check boxes and a few values
 * that turn into the list of GuardRule objects the engine evaluates (Strategy).
 */
public final class TransitionRulesModel {

    static final int MAX_APPROVALS = 5;

    private final Set<IssueField> requiredFields = EnumSet.noneOf(IssueField.class);
    private Role requiredRole;
    private boolean assigneeOnly;
    private int approvals;

    // Reads the rules a transition has today.
    public static TransitionRulesModel of(List<GuardRule> guards) {
        TransitionRulesModel m = new TransitionRulesModel();
        for (GuardRule g : guards) {
            if (g instanceof RequiredFieldGuard f) {
                m.requiredFields.add(f.field());
            } else if (g instanceof RequiredRoleGuard r) {
                m.requiredRole = r.role();
            } else if (g instanceof AssigneeOnlyGuard) {
                m.assigneeOnly = true;
            } else if (g instanceof ApprovedReviewGuard a) {
                m.approvals = a.minimumApprovals();
            }
        }
        return m;
    }

    public void setRequired(IssueField field, boolean required) {
        if (required) {
            requiredFields.add(field);
        } else {
            requiredFields.remove(field);
        }
    }

    public boolean isRequired(IssueField field) {
        return requiredFields.contains(field);
    }

    // null = everybody may use the transition
    public void setRequiredRole(Role role) {
        this.requiredRole = role;
    }

    public Optional<Role> requiredRole() {
        return Optional.ofNullable(requiredRole);
    }

    public void setAssigneeOnly(boolean assigneeOnly) {
        this.assigneeOnly = assigneeOnly;
    }

    public boolean isAssigneeOnly() {
        return assigneeOnly;
    }

    // Text of the field; "" or "0" means no review needed.
    public void setApprovals(String text) {
        String t = text == null ? "" : text.trim();
        try {
            approvals = t.isEmpty() ? 0 : Integer.parseInt(t);
        } catch (NumberFormatException e) {
            approvals = -1;
        }
    }

    public int approvals() {
        return approvals;
    }

    public List<String> errors() {
        List<String> errors = new ArrayList<>();
        if (approvals < 0 || approvals > MAX_APPROVALS) {
            errors.add("Approved reviews: a number from 0 to " + MAX_APPROVALS);
        }
        return errors;
    }

    // Same order as the built-in workflows: fields, who, then reviews.
    public List<GuardRule> toGuards() {
        if (!errors().isEmpty()) {
            throw new IllegalStateException(String.join("; ", errors()));
        }
        List<GuardRule> guards = new ArrayList<>();
        for (IssueField f : IssueField.values()) {
            if (requiredFields.contains(f)) {
                guards.add(new RequiredFieldGuard(f));
            }
        }
        if (requiredRole != null) {
            guards.add(new RequiredRoleGuard(requiredRole));
        }
        if (assigneeOnly) {
            guards.add(new AssigneeOnlyGuard());
        }
        if (approvals > 0) {
            guards.add(new ApprovedReviewGuard(approvals));
        }
        return guards;
    }

    // One line for the list of transitions, e.g. "Only a Reviewer; Needs 1 approved review".
    public String summary() {
        List<GuardRule> guards = errors().isEmpty() ? toGuards() : List.of();
        return guards.isEmpty() ? "no rule" : guards.stream().map(GuardRule::describe).collect(Collectors.joining("; "));
    }
}
