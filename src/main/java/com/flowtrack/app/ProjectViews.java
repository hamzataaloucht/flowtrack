package com.flowtrack.app;

import com.flowtrack.api.Project;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/*
 * Composite pattern: the board, the issue list, the sprint screen and the reports all follow
 * the selected project, but the mediator only knows one BoardPanel. This class is that one panel
 * and passes every call on to the real ones.
 */
public final class ProjectViews implements ScreenMediator.BoardPanel {

    private final List<ScreenMediator.BoardPanel> panels;

    public ProjectViews(List<ScreenMediator.BoardPanel> panels) {
        this.panels = List.copyOf(panels);
    }

    // Adapter for a screen that only needs to know the project (search results do not filter it).
    public static ScreenMediator.BoardPanel following(Consumer<Project> onProject) {
        return new ScreenMediator.BoardPanel() {
            @Override
            public void showProject(Project project) {
                onProject.accept(project);
            }

            @Override
            public void showOnly(Set<Long> issueIds) {
                // not filtered by the search
            }

            @Override
            public void clear() {
                onProject.accept(null);
            }
        };
    }

    @Override
    public void showProject(Project project) {
        panels.forEach(p -> p.showProject(project));
    }

    @Override
    public void showOnly(Set<Long> issueIds) {
        panels.forEach(p -> p.showOnly(issueIds));
    }

    @Override
    public void clear() {
        panels.forEach(ScreenMediator.BoardPanel::clear);
    }

    public int size() {
        return panels.size();
    }
}
