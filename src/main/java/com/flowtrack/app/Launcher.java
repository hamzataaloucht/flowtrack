package com.flowtrack.app;

import javafx.application.Application;

// Separate entry point so the app also starts from a plain jar.
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(MainApp.class, args);
    }
}
