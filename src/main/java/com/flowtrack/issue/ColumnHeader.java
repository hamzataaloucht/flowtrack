package com.flowtrack.issue;

import com.flowtrack.api.Issue;
import java.util.List;

// The texts above the board: one header per column and the total line.
public final class ColumnHeader {

    private ColumnHeader() {
    }

    // "In Progress · 3 · 8 pts" (cards without points count as 0)
    public static String of(BoardModel.Column column) {
        int points = points(column.cards());
        return column.state().name() + " · " + column.cards().size() + (points > 0 ? " · " + points + " pts" : "");
    }

    // "12 issues · 5 done (42%)"
    public static String totals(List<BoardModel.Column> columns) {
        int all = 0;
        int done = 0;
        for (BoardModel.Column c : columns) {
            all += c.cards().size();
            if (c.state().isDone()) {
                done += c.cards().size();
            }
        }
        if (all == 0) {
            return "No issue";
        }
        return (all == 1 ? "1 issue" : all + " issues") + " · " + done + " done (" + Math.round(100.0 * done / all) + "%)";
    }

    private static int points(List<Issue> cards) {
        return cards.stream().mapToInt(i -> i.getStoryPoints() == null ? 0 : i.getStoryPoints()).sum();
    }
}
