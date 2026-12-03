package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.flowtrack.api.Issue;
import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import java.util.List;
import org.junit.jupiter.api.Test;

class ColumnHeaderTest {

    private static final State TODO = new State(1, 1, "To Do", StateCategory.TODO, 0);
    private static final State DOING = new State(2, 1, "In Progress", StateCategory.IN_PROGRESS, 1);
    private static final State DONE = new State(3, 1, "Done", StateCategory.DONE, 2);

    private static Issue card(Integer points) {
        return Issue.builder().title("x").storyPoints(points).build();
    }

    @Test
    void header_showsCountAndPoints() {
        assertEquals("In Progress · 3 · 8 pts",
                ColumnHeader.of(new BoardModel.Column(DOING, List.of(card(5), card(null), card(3)))));
    }

    @Test
    void header_withoutPoints_hidesThem() {
        assertEquals("To Do · 2", ColumnHeader.of(new BoardModel.Column(TODO, List.of(card(null), card(0)))));
        assertEquals("Done · 0", ColumnHeader.of(new BoardModel.Column(DONE, List.of())));
    }

    @Test
    void totals_countTheDoneColumns() {
        List<BoardModel.Column> board = List.of(
                new BoardModel.Column(TODO, List.of(card(1), card(2))),
                new BoardModel.Column(DOING, List.of(card(3))),
                new BoardModel.Column(DONE, List.of(card(5), card(8), card(1), card(1), card(1))));
        assertEquals("8 issues · 5 done (63%)", ColumnHeader.totals(board));
    }

    @Test
    void totals_singularAndEmpty() {
        assertEquals("1 issue · 0 done (0%)", ColumnHeader.totals(List.of(new BoardModel.Column(TODO, List.of(card(1))))));
        assertEquals("No issue", ColumnHeader.totals(List.of(new BoardModel.Column(TODO, List.of()))));
        assertEquals("No issue", ColumnHeader.totals(List.of()));
    }
}
