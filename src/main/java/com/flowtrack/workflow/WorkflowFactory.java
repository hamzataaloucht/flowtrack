package com.flowtrack.workflow;

/*
 * Factory Method pattern: each built-in workflow has its own factory class that knows how to build it.
 * The workflow service installs "every factory" without knowing what each workflow contains.
 */
public interface WorkflowFactory {

    // A new, unsaved workflow (id 0, temporary negative ids for its states and transitions).
    Workflow create();
}
