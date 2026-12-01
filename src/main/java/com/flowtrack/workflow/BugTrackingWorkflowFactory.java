package com.flowtrack.workflow;

import com.flowtrack.api.Role;
import com.flowtrack.api.StateCategory;

// Open -> Confirmed -> In Progress -> In Review -> Closed, or Won't fix.
public final class BugTrackingWorkflowFactory extends BuiltInWorkflowFactory {

    public static final String NAME = "Bug tracking";

    @Override
    protected String name() {
        return NAME;
    }

    @Override
    protected String description() {
        return "For bugs: confirm, fix, review, close. A bug can also be rejected.";
    }

    @Override
    protected void build() {
        state("Open", StateCategory.TODO);
        state("Confirmed", StateCategory.TODO);
        state("In Progress", StateCategory.IN_PROGRESS);
        state("In Review", StateCategory.IN_PROGRESS);
        state("Closed", StateCategory.DONE);
        state("Won't fix", StateCategory.DONE);
        transition("Open", "Confirmed", "Confirm", new RequiredFieldGuard(IssueField.DESCRIPTION));
        transition("Open", "Won't fix", "Reject", new RequiredRoleGuard(Role.REVIEWER));
        transition("Confirmed", "In Progress", "Start", new RequiredFieldGuard(IssueField.ASSIGNEE), new AssigneeOnlyGuard());
        transition("In Progress", "In Review", "Submit for review", new AssigneeOnlyGuard());
        transition("In Review", "In Progress", "Request changes", new RequiredRoleGuard(Role.REVIEWER));
        transition("In Review", "Closed", "Close", new ApprovedReviewGuard(1));
        transition("Closed", "Open", "Reopen");
    }
}
