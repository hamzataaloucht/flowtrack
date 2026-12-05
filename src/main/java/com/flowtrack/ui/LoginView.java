package com.flowtrack.ui;

import com.flowtrack.app.AppInfo;
import com.flowtrack.app.LoginModel;
import java.util.Optional;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

// The first screen. All the logic is in LoginModel; this class only shows it.
public final class LoginView extends VBox {

    private final TextField username = new TextField();
    private final PasswordField password = new PasswordField();
    private final Label error = new Label();

    public LoginView(LoginModel model, Runnable onSuccess) {
        Label title = new Label(AppInfo.NAME);
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold;");
        Label version = new Label("version " + AppInfo.VERSION);
        version.setStyle("-fx-text-fill: #78909c;");

        username.setPromptText("username");
        password.setPromptText("password");
        error.setStyle("-fx-text-fill: #c62828;");
        error.setWrapText(true);

        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Username"), username);
        form.addRow(1, new Label("Password"), password);
        form.setAlignment(Pos.CENTER);

        Button login = new Button("Log in");
        login.setDefaultButton(true);
        login.setOnAction(e -> {
            Optional<String> problem = model.login(username.getText(), password.getText().toCharArray());
            password.clear();
            if (problem.isPresent()) {
                error.setText(problem.get());
                password.requestFocus();
            } else {
                error.setText("");
                onSuccess.run();
            }
        });

        setSpacing(14);
        setPadding(new Insets(40));
        setAlignment(Pos.CENTER);
        getChildren().addAll(title, version, form, login, error);
    }

    public void focus() {
        username.requestFocus();
    }
}
