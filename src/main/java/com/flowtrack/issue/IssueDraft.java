package com.flowtrack.issue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.NewIssueRequest;
import java.util.Set;

// The fields the validator looks at, whether they come from the create form or from an edited issue.
public record IssueDraft(String title, String description, Integer storyPoints, Set<String> labels) {

    public IssueDraft {
        title = title == null ? "" : title;
        description = description == null ? "" : description;
        labels = labels == null ? Set.of() : Set.copyOf(labels);
    }

    public static IssueDraft of(NewIssueRequest request) {
        return new IssueDraft(request.title(), request.description(), request.storyPoints(), request.labels());
    }

    public static IssueDraft of(Issue issue) {
        return new IssueDraft(issue.getTitle(), issue.getDescription(), issue.getStoryPoints(), issue.getLabels());
    }
}
