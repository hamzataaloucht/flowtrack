package com.flowtrack.issue;

import java.util.List;

/*
 * One link of the validation chain (Chain of Responsibility): each check adds its own errors,
 * then passes the draft to the next link. New rules are new links; nobody edits a long if/else.
 */
public abstract class IssueCheck {

    private IssueCheck next;

    // Links the next check and returns it, so a chain reads a.then(b).then(c).
    public IssueCheck then(IssueCheck nextCheck) {
        this.next = nextCheck;
        return nextCheck;
    }

    public final void check(IssueDraft draft, List<String> errors) {
        verify(draft, errors);
        if (next != null) {
            next.check(draft, errors);
        }
    }

    protected abstract void verify(IssueDraft draft, List<String> errors);
}
