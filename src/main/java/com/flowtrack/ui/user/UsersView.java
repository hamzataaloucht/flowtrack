package com.flowtrack.ui.user;

import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.user.UserAdminModel;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

// Admin screen: the accounts, their roles, active or not, and a form to create a new one.
public final class UsersView extends BorderPane {

    private final UserAdminModel model;
    private final ListView<User> list = new ListView<>();
    private final Map<Role, CheckBox> selectedRoles = boxes();
    private final Map<Role, CheckBox> newRoles = boxes();
    private final Button activeButton = new Button("Deactivate");
    private final Label message = new Label();

    public UsersView(UserAdminModel model) {
        this.model = model;

        list.setPrefWidth(320);
        list.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(User u, boolean empty) {
                super.updateItem(u, empty);
                setText(empty || u == null ? null : UserAdminModel.describe(u));
            }
        });
        list.getSelectionModel().selectedItemProperty().addListener((o, a, u) -> select(u));

        Button saveRoles = new Button("Save roles");
        saveRoles.setOnAction(e -> withSelected(u -> show(model.setRoles(u.id(), checked(selectedRoles)))));
        activeButton.setOnAction(e -> withSelected(u -> show(model.setActive(u.id(), !u.active()))));
        VBox selected = new VBox(8, new Label("Roles of the selected user"), row(selectedRoles),
                new HBox(8, saveRoles, activeButton));

        TextField username = new TextField();
        username.setPromptText("username");
        TextField displayName = new TextField();
        displayName.setPromptText("Full name");
        PasswordField password = new PasswordField();
        PasswordField confirm = new PasswordField();
        Button create = new Button("Create account");
        create.setOnAction(e -> {
            Optional<String> problem = model.create(username.getText(), displayName.getText(),
                    password.getText().toCharArray(), confirm.getText().toCharArray(), checked(newRoles));
            password.clear();
            confirm.clear();
            if (problem.isEmpty()) {
                username.clear();
                displayName.clear();
            }
            show(problem);
        });
        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Username"), username);
        form.addRow(1, new Label("Name"), displayName);
        form.addRow(2, new Label("Password"), password);
        form.addRow(3, new Label("Again"), confirm);
        form.addRow(4, new Label("Roles"), row(newRoles));
        form.add(create, 1, 5);

        Button myPassword = new Button("Change my password…");
        myPassword.setOnAction(e -> changeMyPassword());

        VBox right = new VBox(16, selected, new Label("New account"), form, myPassword, message);
        right.setPadding(new Insets(10));
        message.setWrapText(true);
        newRoles.get(Role.DEVELOPER).setSelected(true);

        setLeft(list);
        setCenter(right);
        reload(null);
    }

    private static Map<Role, CheckBox> boxes() {
        Map<Role, CheckBox> map = new EnumMap<>(Role.class);
        for (Role r : Role.values()) {
            map.put(r, new CheckBox(r.label()));
        }
        return map;
    }

    private static HBox row(Map<Role, CheckBox> boxes) {
        HBox row = new HBox(8);
        row.getChildren().addAll(boxes.values());
        return row;
    }

    private static Set<Role> checked(Map<Role, CheckBox> boxes) {
        Set<Role> roles = EnumSet.noneOf(Role.class);
        boxes.forEach((r, b) -> {
            if (b.isSelected()) {
                roles.add(r);
            }
        });
        return roles;
    }

    private void select(User u) {
        selectedRoles.forEach((r, b) -> b.setSelected(u != null && u.roles().contains(r)));
        activeButton.setText(u != null && !u.active() ? "Activate" : "Deactivate");
    }

    private void withSelected(java.util.function.Consumer<User> action) {
        User u = list.getSelectionModel().getSelectedItem();
        if (u != null) {
            action.accept(u);
        }
    }

    private void show(Optional<String> problem) {
        message.setStyle(problem.isPresent() ? "-fx-text-fill: #c62828;" : "-fx-text-fill: #2e7d32;");
        message.setText(problem.orElse("Saved"));
        User u = list.getSelectionModel().getSelectedItem();
        reload(u == null ? null : u.id());
    }

    private void reload(Long keep) {
        list.setItems(FXCollections.observableArrayList(model.users()));
        if (keep != null) {
            list.getItems().stream().filter(u -> u.id() == keep).findFirst()
                    .ifPresent(u -> list.getSelectionModel().select(u));
        }
    }

    private void changeMyPassword() {
        PasswordField current = new PasswordField();
        PasswordField fresh = new PasswordField();
        PasswordField again = new PasswordField();
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        grid.addRow(0, new Label("Current password"), current);
        grid.addRow(1, new Label("New password"), fresh);
        grid.addRow(2, new Label("Again"), again);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Change my password");
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        if (dialog.showAndWait().filter(b -> b == ButtonType.OK).isPresent()) {
            show(model.changeMyPassword(current.getText().toCharArray(), fresh.getText().toCharArray(),
                    again.getText().toCharArray()));
        }
    }
}
