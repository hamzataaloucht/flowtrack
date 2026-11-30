package com.flowtrack.api;

public enum Role {
    REPORTER("Reporter"),
    DEVELOPER("Developer"),
    REVIEWER("Reviewer"),
    ADMIN("Admin");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
