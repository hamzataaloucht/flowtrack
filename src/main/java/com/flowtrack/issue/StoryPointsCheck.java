package com.flowtrack.issue;

import java.util.List;

// Story points: empty, or 0 to 100.
public class StoryPointsCheck extends IssueCheck {

    @Override
    protected void verify(IssueDraft draft, List<String> errors) {
        Integer points = draft.storyPoints();
        if (points != null && (points < 0 || points > 100)) {
            errors.add("Story points must be between 0 and 100");
        }
    }
}
