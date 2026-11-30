package com.flowtrack.api;

import java.util.List;

// Lists the workflows, e.g. for the "new project" form.
public interface WorkflowCatalog {

    List<WorkflowSummary> all();

    // Id of the built-in Scrum workflow, pre-selected for a new project.
    long defaultWorkflowId();
}
