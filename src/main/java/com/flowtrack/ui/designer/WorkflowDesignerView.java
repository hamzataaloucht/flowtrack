package com.flowtrack.ui.designer;

import com.flowtrack.api.FlowTrackException;
import com.flowtrack.api.Session;
import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.Transition;
import com.flowtrack.api.ValidationException;
import com.flowtrack.api.WorkflowSummary;
import com.flowtrack.workflow.Workflow;
import com.flowtrack.workflow.WorkflowLint;
import com.flowtrack.workflow.WorkflowPlantUml;
import com.flowtrack.workflow.WorkflowService;
import com.flowtrack.workflow.designer.ArrowGeometry;
import com.flowtrack.workflow.designer.Commands;
import com.flowtrack.workflow.designer.DesignerCommand;
import com.flowtrack.workflow.designer.DesignerLayout;
import com.flowtrack.workflow.designer.DesignerLayout.Box;
import com.flowtrack.workflow.designer.WorkflowDesigner;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ToolBar;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;

/*
 * Draw your own workflow: states are boxes you can drag, transitions are arrows.
 * Each button runs a Command on the WorkflowDesigner, so Undo / Redo work for everything.
 * Nothing is written to the database before Save.
 */
public final class WorkflowDesignerView extends BorderPane {

    private final WorkflowService workflows;
    private final Session session;
    private final ListView<WorkflowSummary> list = new ListView<>();
    private final ListView<Transition> transitions = new ListView<>();
    private final Pane canvas = new Pane();
    private final Label info = new Label();
    private final Label warnings = new Label();
    private final Button undo = new Button("Undo");
    private final Button redo = new Button("Redo");
    private final Button save = new Button("Save");
    private WorkflowDesigner designer;
    private Long selectedState;

    public WorkflowDesignerView(WorkflowService workflows, Session session) {
        this.workflows = workflows;
        this.session = session;

        list.setPrefWidth(180);
        list.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(WorkflowSummary w, boolean empty) {
                super.updateItem(w, empty);
                setText(empty || w == null ? null : w.name() + (w.isDefault() ? " (built-in)" : ""));
            }
        });
        list.getSelectionModel().selectedItemProperty().addListener((o, old, w) -> {
            if (w != null && (designer == null || designer.workflow().getId() != w.id())) {
                open(w.id());
            }
        });

        Button addState = new Button("Add state");
        addState.setOnAction(e -> addState());
        Button addTransition = new Button("Add transition");
        addTransition.setOnAction(e -> addTransition());
        Button rename = new Button("Rename");
        rename.setOnAction(e -> renameState());
        Button initial = new Button("Set as initial");
        initial.setOnAction(e -> withSelected(id -> run(Commands.setInitialState(id))));
        Button remove = new Button("Delete state");
        remove.setOnAction(e -> withSelected(id -> {
            run(Commands.removeState(id));
            selectedState = null;
        }));
        undo.setOnAction(e -> {
            designer.undo();
            redraw();
        });
        redo.setOnAction(e -> {
            designer.redo();
            redraw();
        });
        save.setOnAction(e -> save());
        Button copy = new Button("Copy workflow…");
        copy.setOnAction(e -> copy());
        Button plantUml = new Button("Copy as PlantUML");
        plantUml.setOnAction(e -> copyPlantUml());
        ToolBar tools = new ToolBar(addState, addTransition, rename, initial, remove, undo, redo, save, copy, plantUml);

        transitions.setPrefHeight(140);
        transitions.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(Transition t, boolean empty) {
                super.updateItem(t, empty);
                setText(empty || t == null ? null : describe(t));
            }
        });
        Button removeTransition = new Button("Delete transition");
        removeTransition.setOnAction(e -> {
            Transition t = transitions.getSelectionModel().getSelectedItem();
            if (t != null) {
                run(Commands.removeTransition(t.id()));
            }
        });
        Button editRules = new Button("Edit rules…");
        editRules.setOnAction(e -> {
            Transition t = transitions.getSelectionModel().getSelectedItem();
            if (t != null) {
                TransitionRulesDialog.edit(t.name(), designer.workflow().guardsOf(t.id()))
                        .ifPresent(guards -> run(Commands.setGuards(t.id(), guards)));
            }
        });
        warnings.setStyle("-fx-text-fill: #e65100;");
        warnings.setWrapText(true);
        VBox bottom = new VBox(6, new Label("Transitions"), transitions,
                new javafx.scene.layout.HBox(8, editRules, removeTransition), info, warnings);
        bottom.setPadding(new Insets(6));

        canvas.setStyle("-fx-background-color: white;");
        canvas.setOnMouseClicked(e -> {
            if (e.getTarget() == canvas) {
                selectedState = null;
                redraw();
            }
        });

        setTop(tools);
        setLeft(list);
        setCenter(new ScrollPane(canvas));
        setBottom(bottom);
        reloadList(null);
    }

    private void reloadList(Long select) {
        List<WorkflowSummary> all = workflows.all();
        list.setItems(FXCollections.observableArrayList(all));
        all.stream().filter(w -> select == null || w.id() == select).findFirst()
                .ifPresent(w -> list.getSelectionModel().select(w));
    }

    private void open(long workflowId) {
        if (designer != null && designer.isDirty() && !confirm("Forget the changes of " + designer.workflow().getName() + "?")) {
            return;
        }
        designer = new WorkflowDesigner(workflows.get(workflowId));
        selectedState = null;
        redraw();
    }

    private void run(DesignerCommand command) {
        if (designer == null) {
            return;
        }
        try {
            designer.run(command);
        } catch (FlowTrackException | IllegalArgumentException ex) {
            info.setText(ex.getMessage());
        }
        redraw();
    }

    private void redraw() {
        canvas.getChildren().clear();
        if (designer == null) {
            return;
        }
        Workflow w = designer.workflow();
        List<Box> boxes = DesignerLayout.boxes(w);
        Map<Long, Box> byId = new HashMap<>();
        boxes.forEach(b -> byId.put(b.stateId(), b));

        for (Transition t : w.transitions()) {
            Box from = byId.get(t.fromStateId());
            Box to = byId.get(t.toStateId());
            if (from == null || to == null) {
                continue;
            }
            boolean twoWay = w.transitionBetween(t.toStateId(), t.fromStateId()).isPresent();
            ArrowGeometry.between(from, to, twoWay).ifPresent(a -> {
                Line line = new Line(a.x1(), a.y1(), a.x2(), a.y2());
                line.setStroke(Color.web("#546e7a"));
                Polygon head = new Polygon(a.x2(), a.y2(), a.leftX(), a.leftY(), a.rightX(), a.rightY());
                head.setFill(Color.web("#546e7a"));
                Label name = new Label(t.name());
                name.setStyle("-fx-font-size: 10px; -fx-background-color: rgba(255,255,255,0.8);");
                name.relocate(a.labelX() - 20, a.labelY() - 8);
                canvas.getChildren().addAll(line, head, name);
            });
        }
        for (Box b : boxes) {
            State s = w.state(b.stateId()).orElseThrow();
            StateBox node = new StateBox(b, s.category(), w.getInitialStateId() == s.id(),
                    selectedState != null && selectedState == s.id());
            node.setOnMousePressed(e -> {
                node.pressedAt(e.getSceneX(), e.getSceneY());
                node.toFront();
            });
            node.setOnMouseDragged(e -> node.dragTo(e.getSceneX(), e.getSceneY()));
            node.setOnMouseReleased(e -> {
                double x = DesignerLayout.snap(node.getLayoutX());
                double y = DesignerLayout.snap(node.getLayoutY());
                selectedState = b.stateId();
                if (x != b.x() || y != b.y()) {
                    run(Commands.moveState(b.stateId(), x, y));
                } else {
                    redraw();
                }
            });
            canvas.getChildren().add(node);
        }
        double[] size = DesignerLayout.canvasSize(boxes);
        canvas.setPrefSize(Math.max(800, size[0]), Math.max(400, size[1]));

        transitions.setItems(FXCollections.observableArrayList(w.transitions()));
        undo.setDisable(!designer.canUndo());
        redo.setDisable(!designer.canRedo());
        undo.setText(designer.canUndo() ? "Undo " + designer.undoLabel() : "Undo");
        redo.setText(designer.canRedo() ? "Redo " + designer.redoLabel() : "Redo");
        save.setDisable(!designer.isDirty());
        info.setText(w.getName() + (designer.isDirty() ? " – not saved" : ""));
        List<String> problems = WorkflowLint.warnings(w);
        warnings.setText(problems.isEmpty() ? "" : "⚠ " + String.join("\n⚠ ", problems));
    }

    private String describe(Transition t) {
        Workflow w = designer.workflow();
        String from = w.state(t.fromStateId()).map(State::name).orElse("?");
        String to = w.state(t.toStateId()).map(State::name).orElse("?");
        int guards = w.guardsOf(t.id()).size();
        return from + " → " + to + "  \"" + t.name() + "\"" + (guards > 0 ? "  (" + guards + " rule(s))" : "");
    }

    private void addState() {
        if (designer == null) {
            return;
        }
        Optional<String> name = ask("New state", "Name of the state", "");
        if (name.isEmpty()) {
            return;
        }
        ChoiceDialog<StateCategory> category = new ChoiceDialog<>(StateCategory.IN_PROGRESS, StateCategory.values());
        category.setHeaderText("Category of " + name.get());
        category.showAndWait().ifPresent(c -> {
            long id = designer.newTempId();
            Box at = DesignerLayout.nextFree(DesignerLayout.boxes(designer.workflow()), id, name.get());
            selectedState = id;
            run(Commands.addState(id, name.get(), c, at.x(), at.y()));
        });
    }

    private void addTransition() {
        if (designer == null) {
            return;
        }
        List<State> states = designer.workflow().states();
        if (states.size() < 2) {
            return;
        }
        Optional<State> from = chooseState("From", states);
        if (from.isEmpty()) {
            return;
        }
        Optional<State> to = chooseState("To", states.stream().filter(s -> s.id() != from.get().id()).toList());
        if (to.isEmpty()) {
            return;
        }
        ask("New transition", "Name of the move (e.g. Start)", "").ifPresent(name ->
                run(Commands.addTransition(designer.newTempId(), from.get().id(), to.get().id(), name)));
    }

    private void renameState() {
        withSelected(id -> {
            String old = designer.workflow().state(id).map(State::name).orElse("");
            ask("Rename state", "New name", old).ifPresent(name -> run(Commands.renameState(id, name)));
        });
    }

    private void save() {
        try {
            Workflow saved = workflows.save(designer.workflow(), session.currentUser());
            designer.saved(saved);
            reloadList(saved.getId());
            redraw();
            info.setText(saved.getName() + " saved");
        } catch (ValidationException ex) {
            error("Cannot save the workflow", String.join("\n", ex.errors()));
        } catch (FlowTrackException ex) {
            error("Cannot save the workflow", ex.getMessage());
        }
    }

    private void copy() {
        if (designer == null) {
            return;
        }
        ask("Copy workflow", "Name of the copy", designer.workflow().getName() + " (copy)").ifPresent(name -> {
            try {
                Workflow c = workflows.copy(designer.workflow().getId(), name, session.currentUser());
                designer = new WorkflowDesigner(c);
                reloadList(c.getId());
                redraw();
            } catch (FlowTrackException ex) {
                error("Cannot copy the workflow", ex.getMessage());
            }
        });
    }

    private void copyPlantUml() {
        if (designer == null) {
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(WorkflowPlantUml.of(designer.workflow()));
        Clipboard.getSystemClipboard().setContent(content);
        info.setText("PlantUML of " + designer.workflow().getName() + " copied: paste it in plantuml.com or the report");
    }

    private void withSelected(java.util.function.LongConsumer action) {
        if (designer == null) {
            return;
        }
        if (selectedState == null) {
            info.setText("Click a state first");
            return;
        }
        action.accept(selectedState);
    }

    private static Optional<State> chooseState(String header, List<State> states) {
        ChoiceDialog<String> d = new ChoiceDialog<>(states.get(0).name(), states.stream().map(State::name).toList());
        d.setHeaderText(header);
        return d.showAndWait().flatMap(n -> states.stream().filter(s -> s.name().equals(n)).findFirst());
    }

    private static Optional<String> ask(String title, String header, String value) {
        TextInputDialog d = new TextInputDialog(value);
        d.setTitle(title);
        d.setHeaderText(header);
        return d.showAndWait().map(String::trim).filter(s -> !s.isEmpty());
    }

    private static boolean confirm(String question) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.OK, ButtonType.CANCEL);
        return a.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    private static void error(String header, String text) {
        Alert a = new Alert(Alert.AlertType.ERROR, text, ButtonType.OK);
        a.setHeaderText(header);
        a.showAndWait();
    }
}
