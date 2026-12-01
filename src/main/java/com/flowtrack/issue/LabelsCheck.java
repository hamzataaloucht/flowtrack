package com.flowtrack.issue;

import java.util.List;
import java.util.TreeSet;
import java.util.regex.Pattern;

// Labels: at most 10, each lowercase letters, digits and '-', 1 to 30 characters, not starting with '-'.
public class LabelsCheck extends IssueCheck {

    static final int MAX_LABELS = 10;
    private static final Pattern LABEL = Pattern.compile("[a-z0-9][a-z0-9-]{0,29}");

    @Override
    protected void verify(IssueDraft draft, List<String> errors) {
        if (draft.labels().size() > MAX_LABELS) {
            errors.add("Too many labels (max " + MAX_LABELS + ")");
        }
        // Sorted, so the messages always come in the same order.
        for (String label : new TreeSet<>(draft.labels())) {
            if (!LABEL.matcher(label).matches()) {
                errors.add("Invalid label '" + label + "'");
            }
        }
    }
}
