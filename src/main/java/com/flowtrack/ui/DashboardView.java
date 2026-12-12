package com.flowtrack.ui;

import com.flowtrack.api.Issue;
import com.flowtrack.api.User;
import com.flowtrack.app.DashboardModel;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;

// "Home" tab: my open issues over all projects and one line per project.
public final class DashboardView extends VBox {

    private final DashboardModel model;
    private final Supplier<User> me;
    private final Label greeting = new Label();
    private final ListView<Issue> mine = new ListView<>();
    private final ListView<DashboardModel.ProjectLine> projects = new ListView<>();

    public DashboardView(DashboardModel model, Supplier<User> me, Consumer<Issue> onOpen) {
        this.model = model;
        this.me = me;
        greeting.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        mine.setPlaceholder(new Label("Nothing assigned to you"));
        mine.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(Issue i, boolean empty) {
                super.updateItem(i, empty);
                setText(empty || i == null ? null : i.getKey() + "  [" + i.getPriority().label() + "]  " + i.getTitle());
            }
        });
        mine.setOnMouseClicked(e -> {
            Issue i = mine.getSelectionModel().getSelectedItem();
            if (i != null && e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                onOpen.accept(i);
            }
        });
        projects.setCellFactory(l -> new ListCell<>() {
            @Override
            protected void updateItem(DashboardModel.ProjectLine p, boolean empty) {
                super.updateItem(p, empty);
                setText(empty || p == null ? null : p.key() + "  " + p.name() + " · " + p.open() + " open"
                        + (p.urgentUnassigned() > 0 ? " · " + p.urgentUnassigned() + " urgent and unassigned" : "")
                        + " · " + p.sprint());
            }
        });
        setSpacing(10);
        setPadding(new Insets(14));
        getChildren().addAll(greeting, new Label("My open issues (double-click to open the project)"), mine,
                new Label("Projects"), projects);
    }

    public void refresh() {
        User user = me.get();
        if (user == null) {
            return;
        }
        greeting.setText(model.greeting(user));
        mine.setItems(FXCollections.observableArrayList(model.myOpenIssues(user)));
        projects.setItems(FXCollections.observableArrayList(model.projectLines()));
    }
}
