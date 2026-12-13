package com.flowtrack.app;

import com.flowtrack.api.Action;
import com.flowtrack.api.Permissions;
import com.flowtrack.api.User;
import com.flowtrack.ui.LoginView;
import com.flowtrack.ui.MainWindow;
import java.nio.file.Path;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

// Opens the database in ~/.flowtrack, shows the login screen, then the main window.
public class MainApp extends Application {

    private AppContext ctx;
    private Stage stage;

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        try {
            ctx = AppContext.open(Path.of(System.getProperty("user.home"), ".flowtrack", "flowtrack.db"));
            ctx.firstStart();
        } catch (RuntimeException e) {
            // e.g. a database made by an older version: say it clearly instead of crashing
            Alert alert = new Alert(Alert.AlertType.ERROR, e.getMessage(), ButtonType.OK);
            alert.setTitle(AppInfo.NAME);
            alert.setHeaderText("FlowTrack cannot open its database");
            alert.showAndWait();
            Platform.exit();
            return;
        }
        showLogin();
        stage.show();
    }

    private void showLogin() {
        LoginView login = new LoginView(new LoginModel(ctx.users(), ctx.session(), ctx.clock()), this::showMain);
        stage.setScene(new Scene(login, 440, 380));
        stage.setTitle(AppInfo.windowTitle(null));
        login.focus();
    }

    private void showMain() {
        User me = ctx.session().currentUser();
        if (Permissions.can(me, Action.CREATE_PROJECT)) {
            new DemoData(ctx.projects(), ctx.issues(), ctx.workflows()).createIfEmpty(me);
        }
        stage.setScene(new Scene(new MainWindow(ctx, this::showLogin), 1200, 760));
        stage.setTitle(AppInfo.windowTitle(me.displayName()));
    }

    @Override
    public void stop() {
        if (ctx != null) {
            ctx.close();
        }
    }
}
