package com.flowtrack.ui;

import com.flowtrack.api.Project;
import com.flowtrack.api.User;
import com.flowtrack.api.WorkflowSummary;
import com.flowtrack.app.ProjectFormModel;
import java.util.List;
import java.util.Optional;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

// "New project…": name, key (proposed from the name), description, workflow.
public final class NewProjectDialog {

    private NewProjectDialog() {
    }

    public static Optional<Project> show(ProjectFormModel model, List<WorkflowSummary> workflows, long defaultWorkflow,
                                         User actor) {
        TextField name = new TextField();
        TextField key = new TextField();
        key.setPrefColumnCount(6);
        TextField description = new TextField();
        ComboBox<WorkflowSummary> workflow = new ComboBox<>(FXCollections.observableArrayList(workflows));
        workflow.setCellFactory(l -> cell());
        workflow.setButtonCell(cell());
        workflows.stream().filter(w -> w.id() == defaultWorkflow).findFirst().ifPresent(workflow::setValue);
        // the key follows the name until the user types his own
        boolean[] keyTouched = {false};
        key.setOnKeyTyped(e -> keyTouched[0] = true);
        name.textProperty().addListener((o, a, b) -> {
            if (!keyTouched[0]) {
                key.setText(ProjectFormModel.suggestKey(b));
            }
        });
        Label errors = new Label();
        errors.setStyle("-fx-text-fill: #c62828;");

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.addRow(0, new Label("Name"), name);
        grid.addRow(1, new Label("Key"), key);
        grid.addRow(2, new Label("Description"), description);
        grid.addRow(3, new Label("Workflow"), workflow);
        grid.add(errors, 0, 4, 2, 1);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("New project");
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Button ok = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        // keep the dialog open while the project is refused
        ok.addEventFilter(ActionEvent.ACTION, e -> {
            long workflowId = workflow.getValue() == null ? defaultWorkflow : workflow.getValue().id();
            Optional<String> problem = model.create(name.getText(), key.getText(), description.getText(), workflowId, actor);
            if (problem.isPresent()) {
                errors.setText(problem.get());
                e.consume();
            }
        });
        if (dialog.showAndWait().filter(b -> b == ButtonType.OK).isEmpty()) {
            return Optional.empty();
        }
        return model.created();
    }

    private static ListCell<WorkflowSummary> cell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(WorkflowSummary w, boolean empty) {
                super.updateItem(w, empty);
                setText(empty || w == null ? null : w.name());
            }
        };
    }
}
