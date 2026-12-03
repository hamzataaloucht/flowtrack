package com.flowtrack.workflow.designer;

import com.flowtrack.workflow.designer.DesignerLayout.Box;
import java.util.Optional;

/*
 * The arrow of a transition between two state boxes: it starts and ends on the border of the boxes
 * (not in their centre) and has a small head. When both A -> B and B -> A exist, each one is moved
 * a little to its own side so the two arrows do not hide each other.
 */
public final class ArrowGeometry {

    static final double HEAD_LENGTH = 10;
    static final double HEAD_WIDTH = 5;
    static final double SIDE_OFFSET = 8;

    public record Arrow(double x1, double y1, double x2, double y2,
                        double leftX, double leftY, double rightX, double rightY) {

        public double labelX() {
            return (x1 + x2) / 2;
        }

        public double labelY() {
            return (y1 + y2) / 2;
        }
    }

    private ArrowGeometry() {
    }

    // Empty when the two boxes have the same centre (nothing sensible to draw).
    public static Optional<Arrow> between(Box from, Box to, boolean twoWay) {
        double dx = to.centerX() - from.centerX();
        double dy = to.centerY() - from.centerY();
        double length = Math.hypot(dx, dy);
        if (length < 1e-9) {
            return Optional.empty();
        }
        double ux = dx / length;
        double uy = dy / length;
        // perpendicular, to the left of the direction
        double px = -uy;
        double py = ux;
        double shift = twoWay ? SIDE_OFFSET : 0;

        double sx = from.centerX() + px * shift;
        double sy = from.centerY() + py * shift;
        double ex = to.centerX() + px * shift;
        double ey = to.centerY() + py * shift;
        double out = toBorder(ux, uy);
        double x1 = sx + ux * out;
        double y1 = sy + uy * out;
        double x2 = ex - ux * out;
        double y2 = ey - uy * out;

        double baseX = x2 - ux * HEAD_LENGTH;
        double baseY = y2 - uy * HEAD_LENGTH;
        return Optional.of(new Arrow(round(x1), round(y1), round(x2), round(y2),
                round(baseX + px * HEAD_WIDTH), round(baseY + py * HEAD_WIDTH),
                round(baseX - px * HEAD_WIDTH), round(baseY - py * HEAD_WIDTH)));
    }

    // Distance from the centre of a box to its border, going in direction (ux, uy).
    static double toBorder(double ux, double uy) {
        double tx = Math.abs(ux) < 1e-9 ? Double.MAX_VALUE : (DesignerLayout.WIDTH / 2) / Math.abs(ux);
        double ty = Math.abs(uy) < 1e-9 ? Double.MAX_VALUE : (DesignerLayout.HEIGHT / 2) / Math.abs(uy);
        return Math.min(tx, ty);
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
