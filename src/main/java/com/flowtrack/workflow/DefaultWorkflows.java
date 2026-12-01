package com.flowtrack.workflow;

import java.util.List;

// The built-in workflows installed on a fresh database.
public final class DefaultWorkflows {

    private DefaultWorkflows() {
    }

    public static List<WorkflowFactory> factories() {
        return List.of(new ScrumWorkflowFactory(), new BugTrackingWorkflowFactory());
    }

    public static Workflow scrum() {
        return new ScrumWorkflowFactory().create();
    }

    public static Workflow bugTracking() {
        return new BugTrackingWorkflowFactory().create();
    }
}
