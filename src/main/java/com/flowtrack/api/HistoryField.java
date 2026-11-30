package com.flowtrack.api;

// Name of a changed field, stored in issue_history.field. Yahya's reports read these values.
public enum HistoryField {
    CREATED("created"),
    TITLE("title"),
    DESCRIPTION("description"),
    TYPE("type"),
    PRIORITY("priority"),
    STATE("state"),
    ASSIGNEE("assignee"),
    SPRINT("sprint"),
    STORY_POINTS("story_points"),
    LABELS("labels"),
    COMPONENT("component");

    private final String dbName;

    HistoryField(String dbName) {
        this.dbName = dbName;
    }

    public String dbName() {
        return dbName;
    }

    public static HistoryField fromDbName(String s) {
        for (HistoryField f : values()) {
            if (f.dbName.equals(s)) {
                return f;
            }
        }
        throw new IllegalArgumentException("Unknown history field: " + s);
    }
}
