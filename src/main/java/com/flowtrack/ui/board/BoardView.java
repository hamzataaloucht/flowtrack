package com.flowtrack.ui.board;

import com.flowtrack.api.HistoryService;
import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.Project;
import com.flowtrack.api.Session;
import com.flowtrack.api.State;
import com.flowtrack.api.TransitionCheck;
import com.flowtrack.api.User;
import com.flowtrack.api.UserService;
import com.flowtrack.api.WorkflowEngine;
import com.flowtrack.app.ScreenMediator;
import com.flowtrack.issue.BoardController;
import com.flowtrack.issue.BoardModel;
import com.flowtrack.issue.ColumnHeader;
import com.flowtrack.issue.CommentService;
import com.flowtrack.issue.IssueCsvExporter;
import com.flowtrack.issue.IssueDetailsService;
import com.flowtrack.issue.ReviewModel;
import com.flowtrack.workflow.ReviewService;
import com.flowtrack.ui.issue.IssueDetailsPane;
import com.flowtrack.ui.issue.IssueFormDialog;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Set;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import com.flowtrack.api.Transition;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.DragEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

/*
 * The Kanban board (the View of MVC). BoardModel holds the columns, BoardController handles a drop,
 * the view only draws. While a card is dragged over a column, the column turns green or red
 * depending on what the workflow engine says.
 */
public final class BoardView extends BorderPane implements ScreenMediator.BoardPanel {

    private static final String COLUMN = "-fx-background-color: #f5f7f8; -fx-background-radius: 6; -fx-padding: 8;";
    private static final String COLUMN_OK = "-fx-background-color: #e8f5e9; -fx-background-radius: 6; -fx-padding: 8;";
    private static final String COLUMN_REFUSED = "-fx-background-color: #ffebee; -fx-background-radius: 6; -fx-padding: 8;";

    private final IssueService issues;
    private final WorkflowEngine engine;
    private final Session session;
    private final UserService users;
    private final BoardController controller;
    private final IssueDetailsPane detailsPane;
    private final HBox columns = new HBox(10);
    private final Label totals = new Label();
    private final Button newIssue = new Button("New issue");
    private final Button export = new Button("Export CSV…");
    private final IssueCsvExporter exporter;
    private Consumer<String> onMessage = m -> { };
    private Project project;
    private BoardModel model;

    public BoardView(IssueService issues, WorkflowEngine engine, Session session, UserService users,
                     HistoryService history) {
        this.issues = issues;
        this.engine = engine;
        this.session = session;
        this.users = users;
        this.controller = new BoardController(issues, session);
        IssueDetailsService details = new IssueDetailsService(issues, history, engine,
                id -> users.findById(id).map(User::displayName).orElse("?"));
        this.detailsPane = new IssueDetailsPane(details, controller, session::currentUser, m -> onMessage.accept(m),
                this::edit);
        this.exporter = new IssueCsvExporter(engine, id -> users.findById(id).map(User::displayName).orElse("?"));

        newIssue.setOnAction(e -> create());
        newIssue.setDisable(true);
        export.setOnAction(e -> exportCsv());
        export.setDisable(true);
        HBox top = new HBox(12, totals, newIssue, export);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(6, 8, 6, 8));

        columns.setPadding(new Insets(8));
        ScrollPane scroll = new ScrollPane(columns);
        scroll.setFitToHeight(true);

        setTop(top);
        setCenter(scroll);
        setRight(detailsPane);
    }

    // Turns on the comments in the details panel.
    public void enableComments(CommentService comments) {
        detailsPane.enableComments(comments, id -> users.findById(id).map(User::displayName).orElse("?"));
    }

    // Turns on the Approve / Request changes buttons in the details panel.
    public void enableReviews(ReviewService reviews) {
        detailsPane.enableReviews(new ReviewModel(reviews));
    }

    public void setOnMessage(Consumer<String> onMessage) {
        this.onMessage = onMessage;
    }

    @Override
    public void showProject(Project newProject) {
        clear();
        project = newProject;
        model = new BoardModel(engine, issues, project);
        issues.addListener(model);
        model.addListener(() -> Platform.runLater(this::redraw));
        newIssue.setDisable(false);
        export.setDisable(false);
        redraw();
    }

    @Override
    public void showOnly(Set<Long> issueIds) {
        if (model != null) {
            model.showOnly(issueIds);
        }
    }

    @Override
    public void clear() {
        if (model != null) {
            issues.removeListener(model);
        }
        model = null;
        project = null;
        newIssue.setDisable(true);
        export.setDisable(true);
        columns.getChildren().clear();
        totals.setText("");
        detailsPane.hide();
    }

    private void redraw() {
        if (model == null) {
            return;
        }
        columns.getChildren().clear();
        for (BoardModel.Column c : model.columns()) {
            columns.getChildren().add(column(c));
        }
        totals.setText(ColumnHeader.totals(model.columns()));
        detailsPane.refresh();
    }

    private VBox column(BoardModel.Column c) {
        Label header = new Label(ColumnHeader.of(c));
        header.setStyle("-fx-font-weight: bold;");
        VBox column = new VBox(8, header);
        column.setPrefWidth(230);
        column.setMinWidth(230);
        column.setStyle(COLUMN);
        VBox.setVgrow(column, Priority.ALWAYS);
        for (Issue i : c.cards()) {
            CardView card = new CardView(i, this::initials, issue -> detailsPane.show(issue.getId()), this::edit);
            card.setOnContextMenuRequested(e -> {
                moveMenu(i).show(card, e.getScreenX(), e.getScreenY());
                e.consume();
            });
            column.getChildren().add(card);
        }
        State state = c.state();
        column.setOnDragOver(e -> {
            if (dragged(e) != null) {
                e.acceptTransferModes(TransferMode.MOVE);
            }
            e.consume();
        });
        column.setOnDragEntered(e -> {
            CardView card = dragged(e);
            if (card != null && card.issue().getStateId() != state.id()) {
                TransitionCheck check = model.canDrop(card.issue(), state.id(), session.currentUser());
                column.setStyle(check.allowed() ? COLUMN_OK : COLUMN_REFUSED);
            }
        });
        column.setOnDragExited(e -> column.setStyle(COLUMN));
        column.setOnDragDropped(e -> {
            CardView card = dragged(e);
            boolean moved = false;
            if (card != null && card.issue().getStateId() != state.id()) {
                BoardController.DropResult r = controller.drop(card.issue().getId(), state.id());
                moved = r.moved();
                onMessage.accept(moved ? card.issue().getKey() + " moved to " + state.name()
                        : String.join(" · ", r.messages()));
            }
            if (card == null) {
                onMessage.accept("The drop was not received: right-click the card and choose Move to");
            }
            e.setDropCompleted(moved);
            e.consume();
        });
        return column;
    }

    // Right-click on a card: the moves the workflow offers to this user (works even where drag and drop does not).
    private ContextMenu moveMenu(Issue issue) {
        ContextMenu menu = new ContextMenu();
        for (Transition t : engine.availableTransitions(issue, session.currentUser())) {
            MenuItem item = new MenuItem("Move to " + engine.state(t.toStateId()).name() + " (" + t.name() + ")");
            item.setOnAction(e -> {
                BoardController.DropResult r = controller.drop(issue.getId(), t.toStateId());
                onMessage.accept(r.moved() ? issue.getKey() + " moved to " + engine.state(t.toStateId()).name()
                        : String.join(" · ", r.messages()));
            });
            menu.getItems().add(item);
        }
        if (menu.getItems().isEmpty()) {
            MenuItem none = new MenuItem("No move allowed from here");
            none.setDisable(true);
            menu.getItems().add(none);
        }
        return menu;
    }

    private static CardView dragged(DragEvent e) {
        return e.getGestureSource() instanceof CardView card && e.getDragboard().hasString() ? card : null;
    }

    private String initials(long userId) {
        return users.findById(userId).map(User::initials).orElse("?");
    }

    private void create() {
        if (project != null) {
            IssueFormDialog.create(issues, project, session.currentUser(), users.findAll())
                    .ifPresent(i -> onMessage.accept(i.getKey() + " created"));
        }
    }

    private void edit(Issue issue) {
        IssueFormDialog.edit(issues, issue, session.currentUser(), users.findAll())
                .ifPresent(i -> onMessage.accept(i.getKey() + " saved"));
    }

    private void exportCsv() {
        if (project == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export the issues of " + project.key());
        chooser.setInitialFileName(project.key() + "-issues.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV file", "*.csv"));
        File file = chooser.showSaveDialog(getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            Files.writeString(file.toPath(), exporter.export(issues.findByProject(project.id())), StandardCharsets.UTF_8);
            onMessage.accept("Exported to " + file.getName());
        } catch (IOException e) {
            onMessage.accept("Could not write " + file.getName() + ": " + e.getMessage());
        }
    }
}
