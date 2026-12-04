package com.flowtrack.ui.sprint;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Project;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.sprint.SprintPlanningModel;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

// Backlog on the left, the chosen sprint on the right, a small form on top to create a sprint.
public final class SprintPlanningView extends BorderPane {

    private final SprintPlanningModel model;
    private final ListView<Issue> backlog = new ListView<>();
    private final ListView<Issue> sprintIssues = new ListView<>();
    private final ComboBox<Sprint> sprints = new ComboBox<>();
    private final Label load = new Label();
    private final Label message = new Label();
    private final TextField name = new TextField();
    private final TextField goal = new TextField();
    private final DatePicker start = new DatePicker();
    private final DatePicker end = new DatePicker();
    private final TextField capacity = new TextField();
    private final Button startSprint = new Button("Start sprint");
    private final Button closeSprint = new Button("Close sprint");
    private Project project;

    public SprintPlanningView(SprintPlanningModel model) {
        this.model = model;

        backlog.setCellFactory(l -> issueCell());
        sprintIssues.setCellFactory(l -> issueCell());
        sprints.setCellFactory(l -> sprintCell());
        sprints.setButtonCell(sprintCell());
        sprints.valueProperty().addListener((o, a, b) -> refreshSprint());

        Button add = new Button("Add to sprint →");
        add.setOnAction(e -> {
            Issue i = backlog.getSelectionModel().getSelectedItem();
            Sprint s = sprints.getValue();
            if (i != null && s != null) {
                show(model.add(s.id(), i.getId()));
            }
        });
        Button remove = new Button("← Back to backlog");
        remove.setOnAction(e -> {
            Issue i = sprintIssues.getSelectionModel().getSelectedItem();
            if (i != null) {
                show(model.remove(i.getId()));
            }
        });
        startSprint.setOnAction(e -> withSprint(s -> show(model.start(s.id()))));
        closeSprint.setOnAction(e -> withSprint(s -> show(model.close(s.id()))));

        name.setPromptText("Sprint name");
        goal.setPromptText("Goal");
        capacity.setPromptText("Capacity (pts)");
        capacity.setPrefColumnCount(6);
        Button create = new Button("Create sprint");
        create.setOnAction(e -> {
            if (project != null) {
                show(model.create(project.id(), name.getText(), goal.getText(), start.getValue(), end.getValue(),
                        capacity.getText()));
            }
        });
        HBox form = new HBox(6, name, goal, start, end, capacity, create);
        form.setAlignment(Pos.CENTER_LEFT);
        form.setPadding(new Insets(8));

        VBox left = new VBox(6, new Label("Backlog"), backlog, add);
        left.setPadding(new Insets(8));
        VBox.setVgrow(backlog, Priority.ALWAYS);
        VBox right = new VBox(6, new HBox(8, sprints, load), sprintIssues, new HBox(8, remove, startSprint, closeSprint));
        right.setPadding(new Insets(8));
        VBox.setVgrow(sprintIssues, Priority.ALWAYS);
        HBox center = new HBox(left, right);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);

        message.setWrapText(true);
        message.setPadding(new Insets(0, 8, 8, 8));
        setTop(form);
        setCenter(center);
        setBottom(message);
    }

    private static ListCell<Issue> issueCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Issue i, boolean empty) {
                super.updateItem(i, empty);
                setText(empty || i == null ? null : i.getKey() + "  " + i.getTitle()
                        + (i.getStoryPoints() == null ? "" : "  (" + i.getStoryPoints() + " pts)"));
            }
        };
    }

    private static ListCell<Sprint> sprintCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(Sprint s, boolean empty) {
                super.updateItem(s, empty);
                setText(empty || s == null ? null : s.name() + " · " + s.status().name().toLowerCase()
                        + " · " + s.startDate() + " → " + s.endDate());
            }
        };
    }

    public void showProject(Project newProject) {
        project = newProject;
        name.setText(project == null ? "" : model.suggestName(project.id()));
        start.setValue(LocalDate.now());
        end.setValue(LocalDate.now().plusDays(13));
        message.setText("");
        refresh(null);
    }

    private void withSprint(java.util.function.Consumer<Sprint> action) {
        if (sprints.getValue() != null) {
            action.accept(sprints.getValue());
        }
    }

    private void show(Optional<String> problem) {
        message.setStyle(problem.isPresent() ? "-fx-text-fill: #c62828;" : "-fx-text-fill: #2e7d32;");
        message.setText(problem.orElse("Done"));
        Sprint s = sprints.getValue();
        refresh(s == null ? null : s.id());
        if (project != null) {
            name.setText(model.suggestName(project.id()));
        }
    }

    private void refresh(Long keepSprint) {
        if (project == null) {
            backlog.getItems().clear();
            sprints.getItems().clear();
            return;
        }
        backlog.setItems(FXCollections.observableArrayList(model.backlog(project.id())));
        List<Sprint> open = model.openSprints(project.id());
        sprints.setItems(FXCollections.observableArrayList(open));
        Sprint select = open.stream().filter(s -> keepSprint != null && s.id() == keepSprint).findFirst()
                .orElse(open.isEmpty() ? null : open.get(0));
        sprints.setValue(select);
        refreshSprint();
    }

    private void refreshSprint() {
        Sprint s = sprints.getValue();
        if (s == null) {
            sprintIssues.getItems().clear();
            load.setText("No open sprint: create one above");
            startSprint.setDisable(true);
            closeSprint.setDisable(true);
            return;
        }
        sprintIssues.setItems(FXCollections.observableArrayList(model.issuesOf(s.id())));
        load.setText(model.capacityText(s) + (model.overCapacity(s) ? "  – over capacity!" : ""));
        load.setStyle(model.overCapacity(s) ? "-fx-text-fill: #c62828;" : "");
        startSprint.setDisable(s.status() != SprintStatus.PLANNED);
        closeSprint.setDisable(s.status() != SprintStatus.ACTIVE);
    }
}
