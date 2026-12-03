package com.flowtrack.ui.board;

import com.flowtrack.api.Issue;
import com.flowtrack.issue.card.Badges;
import com.flowtrack.issue.card.CardColors;
import com.flowtrack.issue.card.CardContent;
import java.util.function.Consumer;
import java.util.function.LongFunction;
import javafx.scene.control.Label;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

// One card of the board. What it shows comes from the card decorators (Badges); it can be dragged.
public final class CardView extends VBox {

    private final Issue issue;

    public CardView(Issue issue, LongFunction<String> initials, Consumer<Issue> onOpen, Consumer<Issue> onEdit) {
        this.issue = issue;
        CardContent content = Badges.standard(issue, initials);

        Label mark = new Label(CardColors.typeMark(issue.getType()));
        mark.setStyle("-fx-text-fill: " + CardColors.typeColor(issue.getType()) + ";");
        Label title = new Label(content.title());
        title.setWrapText(true);
        title.setGraphic(mark);

        FlowPane badges = new FlowPane(4, 4);
        for (String b : content.badges()) {
            Label badge = new Label(b);
            badge.setStyle("-fx-background-color: #eceff1; -fx-background-radius: 8; -fx-padding: 1 6 1 6;"
                    + " -fx-font-size: 11px;");
            badges.getChildren().add(badge);
        }

        setSpacing(4);
        setStyle(CardColors.style(issue));
        getChildren().addAll(title, badges);

        setOnDragDetected(e -> {
            Dragboard db = startDragAndDrop(TransferMode.MOVE);
            ClipboardContent c = new ClipboardContent();
            c.putString(Long.toString(issue.getId()));
            db.setContent(c);
            setOpacity(0.5);
            e.consume();
        });
        setOnDragDone(e -> setOpacity(1));
        setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                onEdit.accept(issue);
            } else if (e.getButton() == MouseButton.PRIMARY) {
                onOpen.accept(issue);
            }
        });
    }

    public Issue issue() {
        return issue;
    }
}
