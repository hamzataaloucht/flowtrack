package com.flowtrack.ui;

import com.flowtrack.app.ScreenMediator;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

// The line at the bottom of the main window.
public final class StatusBarView extends HBox implements ScreenMediator.StatusBar {

    private final Label text = new Label();

    public StatusBarView() {
        setPadding(new Insets(4, 8, 4, 8));
        setStyle("-fx-background-color: #eceff1; -fx-border-color: #cfd8dc; -fx-border-width: 1 0 0 0;");
        getChildren().add(text);
    }

    @Override
    public void show(String message) {
        text.setText(message == null ? "" : message);
    }
}
