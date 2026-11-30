package com.flowtrack.api;

// Observer pattern: screens register one to refresh when an issue changes,
// so IssueService never needs to know about the UI.
@FunctionalInterface
public interface IssueChangeListener {

    // Called after every create, update, move, sprint change or delete (with the last version of the issue).
    void onIssueChanged(Issue issue);
}
