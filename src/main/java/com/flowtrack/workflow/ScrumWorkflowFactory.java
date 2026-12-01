package com.flowtrack.workflow;

import com.flowtrack.api.Role;
import com.flowtrack.api.StateCategory;

// To Do -> In Progress -> In Review -> Done, the default workflow of a new project.
public final class ScrumWorkflowFactory extends BuiltInWorkflowFactory {

    public static final String NAME = "Scrum";

    @Override
    protected String name() {
        return NAME;
    }

    @Override
    protected String description() {
        return "Simple agile flow with a code review before Done.";
    }

    @Override
    protected void build() {
        state("To Do", StateCategory.TODO);
        state("In Progress", StateCategory.IN_PROGRESS);
        state("In Review", StateCategory.IN_PROGRESS);
        state("Done", StateCategory.DONE);
        transition("To Do", "In Progress", "Start", new RequiredFieldGuard(IssueField.ASSIGNEE));
        transition("In Progress", "To Do", "Stop");
        transition("In Progress", "In Review", "Submit for review", new RequiredFieldGuard(IssueField.STORY_POINTS));
        transition("In Review", "In Progress", "Request changes", new RequiredRoleGuard(Role.REVIEWER));
        transition("In Review", "Done", "Approve", new RequiredRoleGuard(Role.REVIEWER), new ApprovedReviewGuard(1));
        transition("Done", "To Do", "Reopen");
    }
}
