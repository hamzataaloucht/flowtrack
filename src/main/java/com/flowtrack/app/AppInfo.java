
package com.flowtrack.app;

public final class AppInfo {

    public static final String NAME = "FlowTrack";
    public static final String VERSION = "1.0.0";

    private AppInfo() {
    }

    // Shown under the title of the login screen.
    public static String about() {
        return NAME + " " + VERSION + " – issue tracker with Kanban board and custom workflows";
    }

    public static String windowTitle(String userName) {
        if (userName == null || userName.isBlank()) {
            return NAME;
        }
        return NAME + " - " + userName.trim();
    }
}
