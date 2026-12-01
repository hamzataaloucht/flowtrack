package com.flowtrack.query.ast;

public enum ValueKind {
    IDENT,     // bug, high, me, current, amine
    STRING,    // "In Review"
    NUMBER,    // 3
    DURATION   // -7d
}
