package com.flowtrack.ui.designer;

import com.flowtrack.api.Role;
import com.flowtrack.workflow.GuardRule;
import com.flowtrack.workflow.IssueField;
import com.flowtrack.workflow.designer.TransitionRulesModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

// "Edit rules…" of a transition: which fields must be filled, who may move, reviews needed.
final class TransitionRulesDialog {

    private TransitionRulesDialog() {
    }

    // The new list of rules, or empty when cancelled.
    static Optional<List<GuardRule>> edit(String transitionName, List<GuardRule> current) {
        TransitionRulesModel model = TransitionRulesModel.of(current);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Rules of \"" + transitionName + "\"");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        VBox fields = new VBox(4);
        for (IssueField f : IssueField.values()) {
            CheckBox box = new CheckBox(f.label() + " must be filled");
            box.setSelected(model.isRequired(f));
            box.selectedProperty().addListener((o, a, b) -> model.setRequired(f, b));
            fields.getChildren().add(box);
        }
        List<String> roleNames = new ArrayList<>();
        roleNames.add("Everybody");
        for (Role r : Role.values()) {
            roleNames.add("Only a " + r.label());
        }
        ComboBox<String> role = new ComboBox<>(FXCollections.observableArrayList(roleNames));
        role.getSelectionModel().select(model.requiredRole().map(r -> r.ordinal() + 1).orElse(0));
        role.getSelectionModel().selectedIndexProperty().addListener((o, a, b) ->
                model.setRequiredRole(b.intValue() <= 0 ? null : Role.values()[b.intValue() - 1]));
        CheckBox assigneeOnly = new CheckBox("Only the assignee of the issue");
        assigneeOnly.setSelected(model.isAssigneeOnly());
        assigneeOnly.selectedProperty().addListener((o, a, b) -> model.setAssigneeOnly(b));
        TextField approvals = new TextField(model.approvals() == 0 ? "" : Integer.toString(model.approvals()));
        approvals.setPrefColumnCount(3);
        Label errors = new Label();
        errors.setStyle("-fx-text-fill: #c62828;");
        Node ok = dialog.getDialogPane().lookupButton(ButtonType.OK);
        approvals.textProperty().addListener((o, a, b) -> {
            model.setApprovals(b);
            errors.setText(String.join("\n", model.errors()));
            ok.setDisable(!model.errors().isEmpty());
        });

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.addRow(0, new Label("Fields"), fields);
        grid.addRow(1, new Label("Who"), role);
        grid.addRow(2, new Label(""), assigneeOnly);
        grid.addRow(3, new Label("Approved reviews"), approvals);
        grid.add(errors, 0, 4, 2, 1);
        dialog.getDialogPane().setContent(grid);

        if (dialog.showAndWait().filter(b -> b == ButtonType.OK).isEmpty() || !model.errors().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(model.toGuards());
    }
}
