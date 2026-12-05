package com.flowtrack.ui;

import com.flowtrack.api.Project;
import com.flowtrack.app.ScreenMediator;
import java.util.List;
import java.util.function.Consumer;
import javafx.collections.FXCollections;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;

// The projects on the left of the main window.
public final class ProjectListView extends ListView<Project> implements ScreenMediator.ProjectList {

    private Consumer<Project> onSelect = p -> { };
    private boolean updating;

    public ProjectListView() {
        setPrefWidth(200);
        setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Project p, boolean empty) {
                super.updateItem(p, empty);
                setText(empty || p == null ? null : p.key() + "  " + p.name());
            }
        });
        getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null && !updating) {
                onSelect.accept(selected);
            }
        });
    }

    public void setOnSelect(Consumer<Project> onSelect) {
        this.onSelect = onSelect;
    }

    @Override
    public void showProjects(List<Project> projects) {
        updating = true;
        setItems(FXCollections.observableArrayList(projects));
        if (!projects.isEmpty()) {
            getSelectionModel().select(0);
        }
        updating = false;
    }
}
