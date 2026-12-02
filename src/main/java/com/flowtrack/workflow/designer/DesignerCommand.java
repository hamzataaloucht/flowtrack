package com.flowtrack.workflow.designer;

import com.flowtrack.workflow.Workflow;

// Command pattern: one user action in the workflow designer, as an object the designer can run and undo.
public interface DesignerCommand {

    void execute(Workflow workflow);

    // Shown in the menu: "Undo Add state 'QA'".
    String label();
}
