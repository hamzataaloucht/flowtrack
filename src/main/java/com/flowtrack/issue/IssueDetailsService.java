package com.flowtrack.issue;

import com.flowtrack.api.HistoryService;
import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.User;
import com.flowtrack.api.WorkflowEngine;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.LongFunction;

// Collects the details of an issue from the issue, history and workflow parts (the view asks only this class).
public final class IssueDetailsService {

    private final IssueService issues;
    private final HistoryService history;
    private final WorkflowEngine engine;
    private final LongFunction<String> userNames;

    public IssueDetailsService(IssueService issues, HistoryService history, WorkflowEngine engine,
                               LongFunction<String> userNames) {
        this.issues = issues;
        this.history = history;
        this.engine = engine;
        this.userNames = userNames;
    }

    // History newest first; moves = what the "Move to" buttons offer to this viewer right now.
    public IssueDetails details(long issueId, User viewer) {
        Issue issue = issues.findById(issueId).orElseThrow(() -> new NotFoundException("Issue " + issueId + " does not exist"));
        List<String> newestFirst = new ArrayList<>(history.historyOf(issueId).stream().map(history::describe).toList());
        Collections.reverse(newestFirst);
        String assignee = issue.getAssigneeId() == null ? "Unassigned" : userNames.apply(issue.getAssigneeId());
        return new IssueDetails(issue, engine.state(issue.getStateId()).name(), assignee,
                userNames.apply(issue.getReporterId()), newestFirst, engine.availableTransitions(issue, viewer));
    }
}
