package com.flowtrack.ui.issue;

import com.flowtrack.api.FlowTrackException;
import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Project;
import com.flowtrack.api.User;
import com.flowtrack.issue.IssueFormModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

/*
 * The "New issue" / "Edit issue" form. Every key stroke goes into IssueFormModel,
 * which says what is wrong; OK stays disabled until the list of errors is empty.
 */
public final class IssueFormDialog {

    private final IssueFormModel model;
    private final Dialog<ButtonType> dialog = new Dialog<>();
    private final Label errors = new Label();
    private final List<Long> assigneeIds = new ArrayList<>();

    private IssueFormDialog(String title, IssueFormModel model, Issue original, List<User> users) {
        this.model = model;
        dialog.setTitle(title);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField titleField = new TextField(model.getTitle());
        titleField.setPrefColumnCount(32);
        TextArea description = new TextArea(original == null ? "" : original.getDescription());
        description.setPrefRowCount(4);
        description.setWrapText(true);
        ComboBox<IssueType> type = new ComboBox<>(FXCollections.observableArrayList(IssueType.values()));
        type.setValue(original == null ? IssueType.TASK : original.getType());
        ComboBox<Priority> priority = new ComboBox<>(FXCollections.observableArrayList(Priority.values()));
        priority.setValue(original == null ? Priority.MEDIUM : original.getPriority());
        TextField points = new TextField(model.getStoryPoints());
        points.setPrefColumnCount(4);
        TextField labels = new TextField(model.getLabels());
        labels.setPromptText("ui, backend");

        List<String> names = new ArrayList<>();
        names.add("Unassigned");
        assigneeIds.add(null);
        for (User u : users) {
            names.add(u.displayName());
            assigneeIds.add(u.id());
        }
        ComboBox<String> assignee = new ComboBox<>(FXCollections.observableArrayList(names));
        Long current = original == null ? null : original.getAssigneeId();
        assignee.getSelectionModel().select(Math.max(0, assigneeIds.indexOf(current)));

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.addRow(0, new Label("Title"), titleField);
        grid.addRow(1, new Label("Description"), description);
        grid.addRow(2, new Label("Type"), type);
        grid.addRow(3, new Label("Priority"), priority);
        grid.addRow(4, new Label("Story points"), points);
        grid.addRow(5, new Label("Labels"), labels);
        grid.addRow(6, new Label("Assignee"), assignee);
        grid.add(errors, 0, 7, 2, 1);
        errors.setStyle("-fx-text-fill: #c62828;");
        dialog.getDialogPane().setContent(grid);

        titleField.textProperty().addListener((o, a, b) -> { model.setTitle(b); refresh(); });
        description.textProperty().addListener((o, a, b) -> { model.setDescription(b); refresh(); });
        type.valueProperty().addListener((o, a, b) -> { model.setType(b); refresh(); });
        priority.valueProperty().addListener((o, a, b) -> { model.setPriority(b); refresh(); });
        points.textProperty().addListener((o, a, b) -> { model.setStoryPoints(b); refresh(); });
        labels.textProperty().addListener((o, a, b) -> { model.setLabels(b); refresh(); });
        assignee.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> {
            int i = b.intValue();
            model.setAssigneeId(i <= 0 ? null : assigneeIds.get(i));
            refresh();
        });
        model.setType(type.getValue());
        model.setPriority(priority.getValue());
        refresh();
    }

    private void refresh() {
        List<String> problems = model.errors();
        errors.setText(String.join("\n", problems));
        Node ok = dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.setDisable(!problems.isEmpty());
    }

    private boolean confirmed() {
        return dialog.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    // Shows the empty form; the created issue, or empty if cancelled or refused.
    public static Optional<Issue> create(IssueService issues, Project project, User actor, List<User> users) {
        IssueFormDialog form = new IssueFormDialog("New issue in " + project.key(), new IssueFormModel(), null, users);
        if (!form.confirmed()) {
            return Optional.empty();
        }
        try {
            return Optional.of(issues.create(form.model.toRequest(project.id()), actor));
        } catch (FlowTrackException e) {
            error(e);
            return Optional.empty();
        }
    }

    public static Optional<Issue> edit(IssueService issues, Issue issue, User actor, List<User> users) {
        IssueFormDialog form = new IssueFormDialog("Edit " + issue.getKey(), IssueFormModel.of(issue), issue, users);
        if (!form.confirmed()) {
            return Optional.empty();
        }
        try {
            return Optional.of(issues.update(form.model.applyTo(issue), actor));
        } catch (FlowTrackException e) {
            error(e);
            return Optional.empty();
        }
    }

    private static void error(FlowTrackException e) {
        Alert alert = new Alert(Alert.AlertType.ERROR, e.getMessage(), ButtonType.OK);
        alert.setHeaderText("Not saved");
        alert.showAndWait();
    }
}
