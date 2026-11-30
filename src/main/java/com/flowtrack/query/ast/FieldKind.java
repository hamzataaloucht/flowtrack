package com.flowtrack.query.ast;

// What kind of value a field takes; the validator and the SQL translator decide from it.
public enum FieldKind {
    NAME,      // a state, label, component or sprint name
    ENUM,      // type or priority
    USER,      // a username or "me"
    NUMBER,    // story points
    DATE,      // "YYYY-MM-DD" or -7d
    TEXT,      // title or description
    KEY        // an issue key like FT-12
}
