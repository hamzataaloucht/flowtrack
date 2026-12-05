package com.flowtrack.ui;

import com.flowtrack.app.AppContext;
import com.flowtrack.app.ScreenMediator;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;

/*
 * The main window after login: projects on the left, issues in the middle,
 * search on top, status at the bottom. The panels only talk through the ScreenMediator.
 */
public final class MainWindow extends BorderPane {

    public MainWindow(AppContext ctx, Runnable onLogout) {
        ProjectListView projects = new ProjectListView();
        IssueListPanel board = new IssueListPanel(ctx.issues(), ctx.workflowEngine());
        SearchBar search = new SearchBar(ctx.search(), ctx.savedFilters(), ctx.session());
        StatusBarView status = new StatusBarView();
        ScreenMediator mediator = new ScreenMediator(projects, board, search, status);

        projects.setOnSelect(mediator::projectSelected);
        search.setOnResults(mediator::searchFinished);
        search.setOnClear(mediator::searchCleared);
        search.setOnError(mediator::error);

        Label user = new Label(ctx.session().currentUser().displayName());
        user.setStyle("-fx-font-weight: bold;");
        Button logout = new Button("Log out");
        logout.setOnAction(e -> {
            mediator.loggedOut();
            ctx.session().logout();
            onLogout.run();
        });
        HBox top = new HBox(10, user, search, logout);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(8));
        HBox.setHgrow(search, javafx.scene.layout.Priority.ALWAYS);

        setTop(top);
        setLeft(projects);
        setCenter(board);
        setBottom(status);

        mediator.loggedIn(ctx.session().currentUser(), ctx.projects().findAll());
    }
}
