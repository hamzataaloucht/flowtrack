package com.flowtrack.app;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Project;
import com.flowtrack.api.User;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/*
 * Mediator pattern: the panels of the main window never talk to each other directly.
 * Each one tells the mediator what happened ("a project was chosen", "a search ran"),
 * and the mediator decides who must react. Adding a panel changes this class only.
 */
public final class ScreenMediator {

    public interface ProjectList {
        void showProjects(List<Project> projects);
    }

    public interface BoardPanel {
        void showProject(Project project);

        // null = show every card again
        void showOnly(Set<Long> issueIds);

        void clear();
    }

    public interface SearchPanel {
        void setProject(Project project);

        void clear();
    }

    public interface StatusBar {
        void show(String message);
    }

    private final ProjectList projects;
    private final BoardPanel board;
    private final SearchPanel search;
    private final StatusBar status;
    private Project current;

    public ScreenMediator(ProjectList projects, BoardPanel board, SearchPanel search, StatusBar status) {
        this.projects = projects;
        this.board = board;
        this.search = search;
        this.status = status;
    }

    public void loggedIn(User user, List<Project> visibleProjects) {
        projects.showProjects(visibleProjects);
        status.show("Welcome, " + user.displayName());
        if (!visibleProjects.isEmpty()) {
            projectSelected(visibleProjects.get(0));
        }
    }

    public void projectSelected(Project project) {
        current = project;
        board.showProject(project);
        search.setProject(project);
        status.show(project.key() + " – " + project.name());
    }

    public void searchFinished(List<Issue> results) {
        board.showOnly(results.stream().map(Issue::getId).collect(Collectors.toSet()));
        status.show(results.size() == 1 ? "1 issue found" : results.size() + " issues found");
    }

    public void searchCleared() {
        board.showOnly(null);
        status.show(current == null ? "" : current.key() + " – " + current.name());
    }

    public void error(String message) {
        status.show(message);
    }

    // A normal message (e.g. "Filter saved"); an empty text clears an old error.
    public void info(String message) {
        status.show(message == null ? "" : message);
    }

    public void loggedOut() {
        current = null;
        board.clear();
        search.clear();
        projects.showProjects(List.of());
        status.show("Logged out");
    }

    public Project currentProject() {
        return current;
    }
}
