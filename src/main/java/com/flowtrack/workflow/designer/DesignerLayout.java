package com.flowtrack.workflow.designer;

import com.flowtrack.api.State;
import com.flowtrack.workflow.Workflow;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Where each state box is drawn on the designer canvas. Pure maths, so the view stays simple.
public final class DesignerLayout {

    public static final double WIDTH = 140;
    public static final double HEIGHT = 50;
    public static final double GRID = 20;
    static final double GAP = 40;
    static final double MARGIN = 40;

    // A state box: top-left corner and size.
    public record Box(long stateId, String name, double x, double y) {

        public double centerX() {
            return x + WIDTH / 2;
        }

        public double centerY() {
            return y + HEIGHT / 2;
        }

        public boolean contains(double px, double py) {
            return px >= x && px <= x + WIDTH && py >= y && py <= y + HEIGHT;
        }
    }

    private DesignerLayout() {
    }

    // Boxes snap to a 20 px grid and never leave the canvas.
    public static double snap(double value) {
        return Math.max(0, Math.round(value / GRID) * GRID);
    }

    // States that were never placed (x = y = 0) go in a row after the right-most placed box.
    public static List<Box> boxes(Workflow workflow) {
        List<Box> boxes = new ArrayList<>();
        double nextX = MARGIN;
        for (State s : workflow.states()) {
            if (s.x() != 0 || s.y() != 0) {
                nextX = Math.max(nextX, s.x() + WIDTH + GAP);
            }
        }
        for (State s : workflow.states()) {
            if (s.x() == 0 && s.y() == 0) {
                boxes.add(new Box(s.id(), s.name(), nextX, MARGIN));
                nextX += WIDTH + GAP;
            } else {
                boxes.add(new Box(s.id(), s.name(), s.x(), s.y()));
            }
        }
        return boxes;
    }

    // The box under the mouse; the last one is drawn on top, so it wins.
    public static Optional<Box> boxAt(List<Box> boxes, double x, double y) {
        for (int i = boxes.size() - 1; i >= 0; i--) {
            if (boxes.get(i).contains(x, y)) {
                return Optional.of(boxes.get(i));
            }
        }
        return Optional.empty();
    }

    // Size the canvas must have to show every box, with a margin.
    public static double[] canvasSize(List<Box> boxes) {
        double w = 0;
        double h = 0;
        for (Box b : boxes) {
            w = Math.max(w, b.x() + WIDTH);
            h = Math.max(h, b.y() + HEIGHT);
        }
        return new double[] {w + MARGIN, h + MARGIN};
    }

    // Where a new state appears: right of everything, on the first row.
    public static Box nextFree(List<Box> boxes, long stateId, String name) {
        double x = MARGIN;
        for (Box b : boxes) {
            x = Math.max(x, b.x() + WIDTH + GAP);
        }
        return new Box(stateId, name, snap(x), MARGIN);
    }
}
