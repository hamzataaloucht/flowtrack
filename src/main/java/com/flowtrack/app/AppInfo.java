package com.flowtrack.app;

public final class AppInfo {

    public static final String NAME = "FlowTrack";
    public static final String VERSION = "0.1.0";

    private AppInfo() {
    }

    public static String windowTitle(String userName) {
        if (userName == null || userName.isBlank()) {
            return NAME;
        }
        return NAME + " - " + userName.trim();
    }
}
