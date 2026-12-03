package com.flowtrack.ui.designer;

import com.flowtrack.api.StateCategory;
import com.flowtrack.workflow.designer.DesignerLayout;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

// One state of the workflow on the designer canvas.
final class StateBox extends StackPane {

    private final long stateId;
    private double pressX;
    private double pressY;

    StateBox(DesignerLayout.Box box, StateCategory category, boolean initial, boolean selected) {
        this.stateId = box.stateId();
        Rectangle r = new Rectangle(DesignerLayout.WIDTH, DesignerLayout.HEIGHT);
        r.setArcWidth(12);
        r.setArcHeight(12);
        r.setFill(fill(category));
        r.setStroke(selected ? Color.web("#1565c0") : Color.web("#607d8b"));
        r.setStrokeWidth(selected ? 3 : initial ? 2 : 1);
        if (initial) {
            r.getStrokeDashArray().addAll(6.0, 3.0);
        }
        Label name = new Label((initial ? "▶ " : "") + box.name());
        name.setMaxWidth(DesignerLayout.WIDTH - 10);
        getChildren().addAll(r, name);
        relocate(box.x(), box.y());
    }

    private static Color fill(StateCategory category) {
        return switch (category) {
            case TODO -> Color.web("#eceff1");
            case IN_PROGRESS -> Color.web("#e3f2fd");
            case DONE -> Color.web("#e8f5e9");
        };
    }

    long stateId() {
        return stateId;
    }

    void pressedAt(double sceneX, double sceneY) {
        pressX = sceneX - getLayoutX();
        pressY = sceneY - getLayoutY();
    }

    void dragTo(double sceneX, double sceneY) {
        relocate(Math.max(0, sceneX - pressX), Math.max(0, sceneY - pressY));
    }
}
