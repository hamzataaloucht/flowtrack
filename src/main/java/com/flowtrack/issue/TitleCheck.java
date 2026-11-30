package com.flowtrack.issue;

import java.util.List;

// Title: trimmed, 1 to 200 characters.
public class TitleCheck extends IssueCheck {

    static final int MAX = 200;

    @Override
    protected void verify(IssueDraft draft, List<String> errors) {
        String title = draft.title().trim();
        if (title.isEmpty()) {
            errors.add("Title is required");
        } else if (title.length() > MAX) {
            errors.add("Title is too long (max " + MAX + ")");
        }
    }
}
