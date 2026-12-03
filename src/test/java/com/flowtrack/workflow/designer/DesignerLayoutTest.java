package com.flowtrack.workflow.designer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.workflow.Workflow;
import com.flowtrack.workflow.designer.DesignerLayout.Box;
import java.util.List;
import org.junit.jupiter.api.Test;

class DesignerLayoutTest {

    private static Workflow workflow(State... states) {
        Workflow w = new Workflow(1, "W", "", false);
        for (State s : states) {
            w.addState(s);
        }
        return w;
    }

    private static State state(long id, String name, int position, double x, double y) {
        return new State(id, 1, name, StateCategory.IN_PROGRESS, position, x, y);
    }

    @Test
    void snap_roundsToTheGridAndStaysPositive() {
        assertEquals(120.0, DesignerLayout.snap(111));
        assertEquals(100.0, DesignerLayout.snap(109.9));
        assertEquals(0.0, DesignerLayout.snap(-35));
    }

    @Test
    void placedStates_keepTheirPosition() {
        List<Box> boxes = DesignerLayout.boxes(workflow(state(1, "To Do", 0, 40, 120), state(2, "Done", 1, 400, 300)));
        assertEquals(List.of(new Box(1, "To Do", 40, 120), new Box(2, "Done", 400, 300)), boxes);
    }

    @Test
    void unplacedStates_goInARowAfterThePlacedOnes() {
        List<Box> boxes = DesignerLayout.boxes(workflow(state(1, "A", 0, 40, 120), state(2, "B", 1, 0, 0),
                state(3, "C", 2, 0, 0)));
        assertEquals(new Box(2, "B", 220, 40), boxes.get(1));
        assertEquals(new Box(3, "C", 400, 40), boxes.get(2));
    }

    @Test
    void nothingPlaced_startsAtTheMargin() {
        List<Box> boxes = DesignerLayout.boxes(workflow(state(1, "A", 0, 0, 0), state(2, "B", 1, 0, 0)));
        assertEquals(40.0, boxes.get(0).x());
        assertEquals(220.0, boxes.get(1).x());
    }

    @Test
    void boxAt_findsTheTopMostBox() {
        List<Box> boxes = List.of(new Box(1, "A", 0, 0), new Box(2, "B", 100, 20));
        assertEquals(1L, DesignerLayout.boxAt(boxes, 10, 10).orElseThrow().stateId());
        assertEquals(2L, DesignerLayout.boxAt(boxes, 120, 30).orElseThrow().stateId());
        assertTrue(DesignerLayout.boxAt(boxes, 500, 500).isEmpty());
        assertEquals(new Box(1, "A", 0, 0).centerX(), 70.0);
        assertEquals(new Box(1, "A", 0, 0).centerY(), 25.0);
    }

    @Test
    void canvasSize_coversEveryBoxPlusAMargin() {
        assertArrayEquals(new double[] {580, 390}, DesignerLayout.canvasSize(List.of(new Box(1, "A", 400, 300),
                new Box(2, "B", 0, 0))));
        assertArrayEquals(new double[] {40, 40}, DesignerLayout.canvasSize(List.of()));
    }

    @Test
    void nextFree_isRightOfEverything() {
        Box b = DesignerLayout.nextFree(List.of(new Box(1, "A", 40, 120), new Box(2, "B", 300, 40)), -5, "QA");
        assertEquals(new Box(-5, "QA", 480, 40), b);
        assertEquals(new Box(-6, "X", 40, 40), DesignerLayout.nextFree(List.of(), -6, "X"));
    }
}
