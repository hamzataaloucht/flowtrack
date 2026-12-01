package com.flowtrack.issue;

import java.util.List;

// Description: at most 10 000 characters (it may be empty).
public class DescriptionCheck extends IssueCheck {

    static final int MAX = 10_000;

    @Override
    protected void verify(IssueDraft draft, List<String> errors) {
        if (draft.description().length() > MAX) {
            errors.add("Description is too long");
        }
    }
}
