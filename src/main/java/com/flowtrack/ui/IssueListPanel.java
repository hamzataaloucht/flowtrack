package com.flowtrack.ui;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.Project;
import com.flowtrack.api.WorkflowEngine;
import com.flowtrack.app.ScreenMediator;
import java.util.List;
import java.util.Set;
import javafx.collections.FXCollections;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;

// All the issues of the project as a plain list (state, key, title). Search results filter it.
public final class IssueListPanel extends ListView<Issue> implements ScreenMediator.BoardPanel {

    private final IssueService issues;
    private final WorkflowEngine engine;
    private Project project;

    public IssueListPanel(IssueService issues, WorkflowEngine engine) {
        this.issues = issues;
        this.engine = engine;
        setPlaceholder(new javafx.scene.control.Label("No issue"));
        setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Issue i, boolean empty) {
                super.updateItem(i, empty);
                setText(empty || i == null ? null
                        : String.format("%-8s %-12s %s", i.getKey(), engine.state(i.getStateId()).name(), i.getTitle()));
            }
        });
    }

    @Override
    public void showProject(Project project) {
        this.project = project;
        showOnly(null);
    }

    @Override
    public void showOnly(Set<Long> issueIds) {
        if (project == null) {
            return;
        }
        List<Issue> all = issues.findByProject(project.id());
        if (issueIds != null) {
            all = all.stream().filter(i -> issueIds.contains(i.getId())).toList();
        }
        setItems(FXCollections.observableArrayList(all));
    }

    @Override
    public void clear() {
        project = null;
        setItems(FXCollections.observableArrayList());
    }
}
