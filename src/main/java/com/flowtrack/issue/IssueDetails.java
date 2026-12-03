package com.flowtrack.issue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Transition;
import java.util.List;

// Everything the side panel shows for one issue.
public record IssueDetails(Issue issue, String stateName, String assignee, String reporter,
                           List<String> history, List<Transition> moves) {

    public IssueDetails {
        history = List.copyOf(history);
        moves = List.copyOf(moves);
    }
}
