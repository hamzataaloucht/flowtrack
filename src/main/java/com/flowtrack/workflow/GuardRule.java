package com.flowtrack.workflow;

/*
 * A condition attached to a transition (Strategy pattern): the engine calls evaluate()
 * on every guard of the transition without knowing what each one checks.
 * Adding a new kind of rule means adding a class, not changing the engine.
 */
public interface GuardRule {

    GuardResult evaluate(GuardContext context);

    GuardType type();

    // The value stored in transition_guards.parameter, e.g. "ASSIGNEE" or "2".
    String parameter();

    // A short sentence for the designer, e.g. "Assignee must be filled".
    String describe();
}
