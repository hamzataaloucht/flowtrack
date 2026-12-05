package com.flowtrack.issue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.WorkflowEngine;
import java.time.Instant;
import java.util.List;
import java.util.function.LongFunction;

// The issues of a board as a CSV file that Excel or LibreOffice can open.
public final class IssueCsvExporter {

    static final String HEADER = "Key,Type,Title,Priority,State,Assignee,Story points,Labels,Created,Resolved";

    private final WorkflowEngine engine;
    private final LongFunction<String> userNames;

    public IssueCsvExporter(WorkflowEngine engine, LongFunction<String> userNames) {
        this.engine = engine;
        this.userNames = userNames;
    }

    public String export(List<Issue> issues) {
        StringBuilder csv = new StringBuilder(HEADER).append('\n');
        for (Issue i : issues) {
            csv.append(String.join(",",
                    cell(i.getKey()),
                    cell(i.getType().label()),
                    cell(i.getTitle()),
                    cell(i.getPriority().label()),
                    cell(engine.state(i.getStateId()).name()),
                    cell(i.getAssigneeId() == null ? "" : userNames.apply(i.getAssigneeId())),
                    i.getStoryPoints() == null ? "" : i.getStoryPoints().toString(),
                    cell(String.join(" ", i.getLabels())),
                    date(i.getCreatedAt()),
                    date(i.getResolvedAt()))).append('\n');
        }
        return csv.toString();
    }

    // RFC 4180: quotes around a value with a comma, a quote or a line break; quotes inside are doubled.
    static String cell(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static String date(Instant instant) {
        return instant == null ? "" : instant.toString();
    }
}
