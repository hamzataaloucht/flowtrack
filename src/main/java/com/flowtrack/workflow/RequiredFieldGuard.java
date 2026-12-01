package com.flowtrack.workflow;

import java.util.Objects;

// The move is allowed only if the issue has this field filled in, e.g. an assignee before "Start".
public record RequiredFieldGuard(IssueField field) implements GuardRule {

    public RequiredFieldGuard {
        Objects.requireNonNull(field, "field");
    }

    @Override
    public GuardResult evaluate(GuardContext context) {
        return field.isFilledIn(context.issue())
                ? GuardResult.pass()
                : GuardResult.fail("Field '" + field.label() + "' must be filled");
    }

    @Override
    public GuardType type() {
        return GuardType.REQUIRED_FIELD;
    }

    @Override
    public String parameter() {
        return field.name();
    }

    @Override
    public String describe() {
        return field.label() + " must be filled";
    }
}
