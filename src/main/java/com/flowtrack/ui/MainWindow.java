package com.flowtrack.ui;

import com.flowtrack.api.Action;
import com.flowtrack.api.Permissions;
import com.flowtrack.api.User;
import com.flowtrack.app.AppContext;
import com.flowtrack.app.DashboardModel;
import com.flowtrack.app.ProjectFormModel;
import com.flowtrack.app.ProjectViews;
import com.flowtrack.app.ScreenMediator;
import com.flowtrack.sprint.SprintPlanningModel;
import com.flowtrack.ui.board.BoardView;
import com.flowtrack.ui.designer.WorkflowDesignerView;
import com.flowtrack.ui.sprint.ReportsView;
import com.flowtrack.ui.sprint.SprintPlanningView;
import com.flowtrack.ui.user.UsersView;
import com.flowtrack.user.UserAdminModel;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/*
 * The main window after login: projects on the left, the tabs in the middle,
 * search on top, status at the bottom. The panels only talk through the ScreenMediator; the tabs that
 * follow the project are grouped behind one ProjectViews (Composite).
 */
public final class MainWindow extends BorderPane {

    public MainWindow(AppContext ctx, Runnable onLogout) {
        User me = ctx.session().currentUser();
        ProjectListView projects = new ProjectListView();
        SearchBar search = new SearchBar(ctx.search(), ctx.savedFilters(), ctx.session());
        StatusBarView status = new StatusBarView();

        BoardView board = new BoardView(ctx.issues(), ctx.workflowEngine(), ctx.session(), ctx.users(), ctx.history());
        board.enableComments(ctx.comments());
        board.enableReviews(ctx.reviews());
        IssueListPanel list = new IssueListPanel(ctx.issues(), ctx.workflowEngine());
        SprintPlanningView sprints = new SprintPlanningView(new SprintPlanningModel(ctx.sprints(), ctx.issues(),
                ctx.session()));
        ReportsView reports = new ReportsView(ctx.sprints(), ctx.issues(), ctx.clock());
        ProjectViews views = new ProjectViews(List.of(board, list, ProjectViews.following(sprints::showProject),
                ProjectViews.following(reports::showProject)));

        ScreenMediator mediator = new ScreenMediator(projects, views, search, status);
        projects.setOnSelect(mediator::projectSelected);
        search.setOnResults(mediator::searchFinished);
        search.setOnClear(mediator::searchCleared);
        search.setOnError(mediator::error);
        search.setOnInfo(mediator::info);
        board.setOnMessage(mediator::error);

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        Tab boardTab = new Tab("Board", board);
        DashboardView home = new DashboardView(new DashboardModel(ctx.projects(), ctx.issues(), ctx.sprints(),
                ctx.clock()), ctx.session()::currentUser, issue -> {
                    projects.getItems().stream().filter(p -> p.id() == issue.getProjectId()).findFirst()
                            .ifPresent(p -> projects.getSelectionModel().select(p));
                    tabs.getSelectionModel().select(boardTab);
                });
        Tab homeTab = new Tab("Home", home);
        Tab listTab = new Tab("List", list);
        Tab sprintTab = new Tab("Sprints", sprints);
        Tab reportTab = new Tab("Reports", reports);
        tabs.getTabs().add(homeTab);
        tabs.getTabs().add(boardTab);
        tabs.getTabs().add(listTab);
        tabs.getTabs().add(sprintTab);
        tabs.getTabs().add(reportTab);
        if (Permissions.can(me, Action.MANAGE_WORKFLOWS)) {
            tabs.getTabs().add(new Tab("Workflows", new WorkflowDesignerView(ctx.workflows(), ctx.session())));
        }
        if (Permissions.can(me, Action.MANAGE_USERS)) {
            tabs.getTabs().add(new Tab("Users", new UsersView(new UserAdminModel(ctx.users(), ctx.session()))));
        }
        // The other tabs may have changed the data: show it fresh when a tab is opened.
        tabs.getSelectionModel().selectedItemProperty().addListener((o, old, tab) -> {
            if (tab == homeTab) {
                home.refresh();
            }
            if (mediator.currentProject() == null) {
                return;
            }
            if (tab == sprintTab) {
                sprints.showProject(mediator.currentProject());
            } else if (tab == reportTab) {
                reports.showProject(mediator.currentProject());
            } else if (tab == listTab) {
                list.showProject(mediator.currentProject());
            }
        });

        Label user = new Label(me.displayName());
        user.setStyle("-fx-font-weight: bold;");
        Button newProject = new Button("New project…");
        newProject.setVisible(Permissions.can(me, Action.CREATE_PROJECT));
        newProject.setManaged(newProject.isVisible());
        newProject.setOnAction(e -> NewProjectDialog.show(new ProjectFormModel(ctx.projects()), ctx.workflows().all(),
                ctx.workflows().defaultWorkflowId(), ctx.session().currentUser()).ifPresent(p -> {
                    projects.showProjects(ctx.projects().findAll());
                    projects.getItems().stream().filter(x -> x.id() == p.id()).findFirst()
                            .ifPresent(x -> projects.getSelectionModel().select(x));
                    status.show("Project " + p.key() + " created");
                    tabs.getSelectionModel().select(boardTab);
                }));
        Button logout = new Button("Log out");
        logout.setOnAction(e -> {
            mediator.loggedOut();
            ctx.session().logout();
            onLogout.run();
        });
        HBox top = new HBox(10, user, search, newProject, logout);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(8));
        HBox.setHgrow(search, javafx.scene.layout.Priority.ALWAYS);

        VBox left = new VBox(projects);
        VBox.setVgrow(projects, javafx.scene.layout.Priority.ALWAYS);
        setTop(top);
        setLeft(left);
        setCenter(tabs);
        setBottom(status);

        mediator.loggedIn(me, ctx.projects().findAll());
        home.refresh();
    }
}
