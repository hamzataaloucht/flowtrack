package com.flowtrack.api;

// Everything that needs a permission check.
public enum Action {
    CREATE_ISSUE,
    EDIT_ISSUE,
    DELETE_ISSUE,
    MOVE_ISSUE,
    COMMENT,
    REVIEW,
    PLAN_SPRINT,
    CREATE_PROJECT,
    MANAGE_WORKFLOWS,
    MANAGE_USERS
}
