package com.flowtrack.query.ast;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/*
 * The searchable fields and what each one allows. The ORDER BY column comes from here,
 * never from the user's text, so it cannot be used for SQL injection.
 */
public enum Field {
    STATUS("status", FieldKind.NAME, EnumSet.of(Operator.EQ, Operator.NEQ, Operator.IN), false, null),
    TYPE("type", FieldKind.ENUM, EnumSet.of(Operator.EQ, Operator.NEQ, Operator.IN), false, "i.type"),
    PRIORITY("priority", FieldKind.ENUM, EnumSet.of(Operator.EQ, Operator.NEQ, Operator.LT, Operator.LTE,
            Operator.GT, Operator.GTE, Operator.IN), false, "i.priority"),
    ASSIGNEE("assignee", FieldKind.USER, EnumSet.of(Operator.EQ, Operator.NEQ, Operator.IN), true, null),
    REPORTER("reporter", FieldKind.USER, EnumSet.of(Operator.EQ, Operator.NEQ, Operator.IN), false, null),
    LABEL("label", FieldKind.NAME, EnumSet.of(Operator.EQ, Operator.NEQ, Operator.IN), true, null),
    COMPONENT("component", FieldKind.NAME, EnumSet.of(Operator.EQ, Operator.NEQ, Operator.IN), true, null),
    SPRINT("sprint", FieldKind.NAME, EnumSet.of(Operator.EQ, Operator.NEQ), true, null),
    POINTS("points", FieldKind.NUMBER, EnumSet.of(Operator.EQ, Operator.NEQ, Operator.LT, Operator.LTE,
            Operator.GT, Operator.GTE), true, "i.story_points"),
    CREATED("created", FieldKind.DATE, dateOperators(), false, "i.created_at"),
    UPDATED("updated", FieldKind.DATE, dateOperators(), false, "i.updated_at"),
    RESOLVED("resolved", FieldKind.DATE, dateOperators(), true, "i.resolved_at"),
    TEXT("text", FieldKind.TEXT, EnumSet.of(Operator.CONTAINS), false, null),
    KEY("key", FieldKind.KEY, EnumSet.of(Operator.EQ, Operator.CONTAINS), false, "i.id");

    private final String fieldName;
    private final FieldKind kind;
    private final Set<Operator> operators;
    private final boolean canBeEmpty;
    private final String sortColumn;

    Field(String fieldName, FieldKind kind, Set<Operator> operators, boolean canBeEmpty, String sortColumn) {
        this.fieldName = fieldName;
        this.kind = kind;
        this.operators = operators;
        this.canBeEmpty = canBeEmpty;
        this.sortColumn = sortColumn;
    }

    private static Set<Operator> dateOperators() {
        return EnumSet.of(Operator.EQ, Operator.LT, Operator.LTE, Operator.GT, Operator.GTE);
    }

    public String fieldName() {
        return fieldName;
    }

    public FieldKind kind() {
        return kind;
    }

    public boolean allows(Operator op) {
        return operators.contains(op);
    }

    // "assignee IS EMPTY" makes sense, "type IS EMPTY" does not.
    public boolean canBeEmpty() {
        return canBeEmpty;
    }

    public boolean sortable() {
        return sortColumn != null;
    }

    // Throws for a field that cannot be sorted: the validator checks sortable() first.
    public String sortColumn() {
        if (sortColumn == null) {
            throw new IllegalStateException("Cannot sort by '" + fieldName + "'");
        }
        return sortColumn;
    }

    public static Optional<Field> fromName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        String lower = name.trim().toLowerCase(Locale.ROOT);
        for (Field f : values()) {
            if (f.fieldName.equals(lower)) {
                return Optional.of(f);
            }
        }
        return Optional.empty();
    }
}
