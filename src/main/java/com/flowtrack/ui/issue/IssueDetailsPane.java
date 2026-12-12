package com.flowtrack.ui.issue;

import com.flowtrack.api.Comment;
import com.flowtrack.api.FlowTrackException;
import com.flowtrack.api.Issue;
import com.flowtrack.api.Transition;
import com.flowtrack.api.User;
import com.flowtrack.issue.BoardController;
import com.flowtrack.issue.CommentService;
import com.flowtrack.issue.IssueDetails;
import com.flowtrack.issue.IssueDetailsService;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import java.util.function.LongFunction;
import java.util.function.Supplier;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

// The panel on the right of the board: details, "Move to" buttons and the history of the selected issue.
public final class IssueDetailsPane extends VBox {

    private final IssueDetailsService details;
    private final BoardController controller;
    private final Supplier<User> viewer;
    private final Consumer<String> onMessage;
    private final Consumer<Issue> onEdit;
    private final Label title = new Label();
    private final Label fields = new Label();
    private final Label description = new Label();
    private final FlowPane moves = new FlowPane(6, 6);
    private final ListView<String> history = new ListView<>();
    private final ListView<String> commentList = new ListView<>();
    private final TextArea newComment = new TextArea();
    private final VBox commentBox = new VBox(6);
    private CommentService comments;
    private LongFunction<String> names = id -> "user #" + id;
    private Long shown;

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMM HH:mm").withZone(ZoneId.systemDefault());

    public IssueDetailsPane(IssueDetailsService details, BoardController controller, Supplier<User> viewer,
                            Consumer<String> onMessage, Consumer<Issue> onEdit) {
        this.details = details;
        this.controller = controller;
        this.viewer = viewer;
        this.onMessage = onMessage;
        this.onEdit = onEdit;
        title.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        title.setWrapText(true);
        description.setWrapText(true);
        history.setPrefHeight(220);
        setSpacing(8);
        setPadding(new Insets(10));
        setPrefWidth(300);
        newComment.setPromptText("Write a comment…");
        newComment.setPrefRowCount(3);
        newComment.setWrapText(true);
        commentList.setPrefHeight(160);
        Button post = new Button("Comment");
        post.setOnAction(e -> postComment());
        commentBox.getChildren().addAll(new Label("Comments"), commentList, newComment, post);
        commentBox.setVisible(false);
        commentBox.setManaged(false);
        getChildren().addAll(title, fields, description, new Label("Move to"), moves, commentBox, new Label("History"),
                history);
        setVisible(false);
    }

    // Comments are shown once the service is given (AppContext has it since Day 7).
    public void enableComments(CommentService service, LongFunction<String> userNames) {
        this.comments = service;
        this.names = userNames;
        commentBox.setVisible(true);
        commentBox.setManaged(true);
    }

    private void postComment() {
        if (comments == null || shown == null) {
            return;
        }
        try {
            comments.add(shown, newComment.getText(), viewer.get());
            newComment.clear();
            show(shown);
        } catch (FlowTrackException e) {
            onMessage.accept(e.getMessage());
        }
    }

    private void showComments(long issueId) {
        if (comments == null) {
            return;
        }
        commentList.setItems(FXCollections.observableArrayList(comments.commentsOf(issueId).stream()
                .map(this::line).toList()));
    }

    private String line(Comment c) {
        return names.apply(c.authorId()) + ", " + WHEN.format(c.createdAt()) + (c.isEdited() ? " (edited)" : "")
                + "\n" + c.body();
    }

    public void show(long issueId) {
        IssueDetails d;
        try {
            d = details.details(issueId, viewer.get());
        } catch (FlowTrackException e) {
            hide();
            return;
        }
        shown = issueId;
        Issue i = d.issue();
        title.setText(i.getKey() + "  " + i.getTitle());
        fields.setText(i.getType() + " · " + i.getPriority() + " · " + d.stateName()
                + "\nAssignee: " + d.assignee() + "\nReporter: " + d.reporter()
                + (i.getStoryPoints() == null ? "" : "\nStory points: " + i.getStoryPoints()));
        description.setText(i.getDescription());
        moves.getChildren().clear();
        for (Transition t : d.moves()) {
            Button b = new Button(t.name());
            b.setOnAction(e -> {
                BoardController.DropResult r = controller.drop(i.getId(), t.toStateId());
                if (!r.moved()) {
                    onMessage.accept(String.join("\n", r.messages()));
                }
                show(i.getId());
            });
            moves.getChildren().add(b);
        }
        Button edit = new Button("Edit…");
        edit.setOnAction(e -> onEdit.accept(i));
        moves.getChildren().add(edit);
        history.setItems(FXCollections.observableArrayList(d.history()));
        showComments(issueId);
        setVisible(true);
    }

    // Shows the same issue again after a change somewhere else.
    public void refresh() {
        if (shown != null) {
            show(shown);
        }
    }

    public void hide() {
        shown = null;
        setVisible(false);
    }
}
