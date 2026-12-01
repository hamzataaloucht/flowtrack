package com.flowtrack.workflow;

import com.flowtrack.api.Issue;

// Only the assignee may do the move. When nobody is assigned, anyone may.
public record AssigneeOnlyGuard() implements GuardRule {

    @Override
    public GuardResult evaluate(GuardContext context) {
        Issue issue = context.issue();
        Long assignee = issue.getAssigneeId();
        if (assignee == null || assignee == context.actor().id()) {
            return GuardResult.pass();
        }
        return GuardResult.fail("Only the assignee (" + context.userNames().apply(assignee) + ") can move this issue");
    }

    @Override
    public GuardType type() {
        return GuardType.ASSIGNEE_ONLY;
    }

    @Override
    public String parameter() {
        return "";
    }

    @Override
    public String describe() {
        return "Only the assignee";
    }
}
