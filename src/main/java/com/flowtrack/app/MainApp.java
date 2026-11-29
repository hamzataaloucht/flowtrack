package com.flowtrack.app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        Label label = new Label(AppInfo.NAME + " " + AppInfo.VERSION);
        stage.setScene(new Scene(new StackPane(label), 640, 400));
        stage.setTitle(AppInfo.windowTitle(null));
        stage.show();
    }
}
