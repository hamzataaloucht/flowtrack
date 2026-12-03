package com.flowtrack.workflow.designer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.workflow.designer.ArrowGeometry.Arrow;
import com.flowtrack.workflow.designer.DesignerLayout.Box;
import org.junit.jupiter.api.Test;

class ArrowGeometryTest {

    private static final Box LEFT = new Box(1, "To Do", 0, 0);
    private static final Box RIGHT = new Box(2, "Done", 200, 0);
    private static final Box BELOW = new Box(3, "QA", 0, 150);

    @Test
    void horizontalArrow_goesFromBorderToBorder() {
        Arrow a = ArrowGeometry.between(LEFT, RIGHT, false).orElseThrow();
        assertEquals(new Arrow(140, 25, 200, 25, 190, 30, 190, 20), a);
        assertEquals(170.0, a.labelX());
        assertEquals(25.0, a.labelY());
    }

    @Test
    void verticalArrow_usesTheTopAndBottomBorders() {
        Arrow a = ArrowGeometry.between(LEFT, BELOW, false).orElseThrow();
        assertEquals(70.0, a.x1());
        assertEquals(50.0, a.y1());
        assertEquals(70.0, a.x2());
        assertEquals(150.0, a.y2());
    }

    @Test
    void twoWayArrows_moveToOppositeSides() {
        Arrow there = ArrowGeometry.between(LEFT, RIGHT, true).orElseThrow();
        Arrow back = ArrowGeometry.between(RIGHT, LEFT, true).orElseThrow();
        assertEquals(33.0, there.y1());
        assertEquals(17.0, back.y1());
        assertEquals(140.0, there.x1());
        assertEquals(200.0, back.x1());
    }

    @Test
    void diagonalArrow_stopsOnTheBorder() {
        Arrow a = ArrowGeometry.between(LEFT, new Box(4, "X", 400, 400), false).orElseThrow();
        assertEquals(95.0, a.x1());
        assertEquals(50.0, a.y1());
        assertEquals(445.0, a.x2());
        assertEquals(400.0, a.y2());
    }

    @Test
    void sameCentre_noArrow() {
        assertTrue(ArrowGeometry.between(LEFT, new Box(9, "Copy", 0, 0), false).isEmpty());
    }

    @Test
    void toBorder_takesTheNearestSide() {
        assertEquals(70.0, ArrowGeometry.toBorder(1, 0));
        assertEquals(25.0, ArrowGeometry.toBorder(0, -1));
    }
}
