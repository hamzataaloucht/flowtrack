package com.flowtrack.app;

import com.flowtrack.api.Action;
import com.flowtrack.api.Permissions;
import com.flowtrack.api.User;
import com.flowtrack.ui.LoginView;
import com.flowtrack.ui.MainWindow;
import java.nio.file.Path;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

// Opens the database in ~/.flowtrack, shows the login screen, then the main window.
public class MainApp extends Application {

    private AppContext ctx;
    private Stage stage;

    @Override
    public void start(Stage primaryStage) {
        stage = primaryStage;
        ctx = AppContext.open(Path.of(System.getProperty("user.home"), ".flowtrack", "flowtrack.db"));
        ctx.firstStart();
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
