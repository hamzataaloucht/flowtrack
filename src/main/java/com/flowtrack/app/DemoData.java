package com.flowtrack.app;

import com.flowtrack.api.IssueService;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Project;
import com.flowtrack.api.ProjectService;
import com.flowtrack.api.User;
import com.flowtrack.api.WorkflowCatalog;
import java.util.List;
import java.util.Set;

/*
 * On the very first start the board would be empty, which is not very helpful.
 * This creates one small project with a few issues so the user can try the board right away.
 */
public final class DemoData {

    static final String KEY = "FT";

    private final ProjectService projects;
    private final IssueService issues;
    private final WorkflowCatalog workflows;

    public DemoData(ProjectService projects, IssueService issues, WorkflowCatalog workflows) {
        this.projects = projects;
        this.issues = issues;
        this.workflows = workflows;
    }

    // Returns false (and does nothing) as soon as one project exists.
    public boolean createIfEmpty(User actor) {
        if (!projects.findAll().isEmpty()) {
            return false;
        }
        Project p = projects.create("FlowTrack", KEY, "Our own issue tracker, tracked in itself.",
                workflows.defaultWorkflowId(), actor);
        for (NewIssueRequest r : issues(p.id(), actor.id())) {
            issues.create(r, actor);
        }
        return true;
    }

    private static List<NewIssueRequest> issues(long project, long me) {
        return List.of(
                new NewIssueRequest(project, IssueType.STORY, "Drag cards between columns",
                        "As a developer I move my issue on the board.", Priority.HIGH, me, 5, null, Set.of("board")),
                new NewIssueRequest(project, IssueType.BUG, "Search ignores the priority",
                        "priority >= high returns everything.", Priority.HIGHEST, null, 3, null, Set.of("search")),
                new NewIssueRequest(project, IssueType.TASK, "Write the user guide",
                        "", Priority.LOW, null, 2, null, Set.of("docs")),
                new NewIssueRequest(project, IssueType.STORY, "Velocity chart for the last sprints",
                        "", Priority.MEDIUM, me, 8, null, Set.of("reports")));
    }
}
