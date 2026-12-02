package com.flowtrack.issue.card;

import com.flowtrack.api.Issue;
import java.util.List;

// The plain card: "FT-3 Login fails", no badge. Decorators add the badges around it.
public final class BasicCard implements CardContent {

    private final Issue issue;

    public BasicCard(Issue issue) {
        this.issue = issue;
    }

    @Override
    public String title() {
        return issue.getKey() + " " + issue.getTitle();
    }

    @Override
    public List<String> badges() {
        return List.of();
    }
}
