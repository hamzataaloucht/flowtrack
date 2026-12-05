package com.flowtrack.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.flowtrack.api.Project;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ProjectViewsTest {

    private static final Project FT = new Project(1, "FT", "FlowTrack", "", 1, 1, Instant.parse("2026-12-01T09:00:00Z"));

    // Writes down every call it gets.
    private static final class Recorder implements ScreenMediator.BoardPanel {
        final List<String> calls = new ArrayList<>();
        private final String name;

        Recorder(String name) {
            this.name = name;
        }

        @Override
        public void showProject(Project project) {
            calls.add(name + " show " + project.key());
        }

        @Override
        public void showOnly(Set<Long> issueIds) {
            calls.add(name + " only " + (issueIds == null ? "all" : issueIds.size()));
        }

        @Override
        public void clear() {
            calls.add(name + " clear");
        }
    }

    @Test
    void everyCallReachesEveryPanel_inOrder() {
        Recorder board = new Recorder("board");
        Recorder list = new Recorder("list");
        ProjectViews views = new ProjectViews(List.of(board, list));
        views.showProject(FT);
        views.showOnly(Set.of(1L, 2L));
        views.showOnly(null);
        views.clear();
        assertEquals(List.of("board show FT", "board only 2", "board only all", "board clear"), board.calls);
        assertEquals(List.of("list show FT", "list only 2", "list only all", "list clear"), list.calls);
        assertEquals(2, views.size());
    }

    @Test
    void following_onlyCaresAboutTheProject() {
        List<String> seen = new ArrayList<>();
        ScreenMediator.BoardPanel sprints = ProjectViews.following(p -> seen.add(p == null ? "none" : p.key()));
        sprints.showProject(FT);
        sprints.showOnly(Set.of(4L));
        sprints.clear();
        assertEquals(List.of("FT", "none"), seen);
    }

    @Test
    void worksBehindTheMediator() {
        Recorder board = new Recorder("board");
        List<String> seen = new ArrayList<>();
        ProjectViews views = new ProjectViews(List.of(board, ProjectViews.following(p -> seen.add(p == null ? "-" : p.key()))));
        List<String> status = new ArrayList<>();
        ScreenMediator mediator = new ScreenMediator(projects -> { }, views, new ScreenMediator.SearchPanel() {
            @Override
            public void setProject(Project project) {
            }

            @Override
            public void clear() {
            }
        }, status::add);
        mediator.projectSelected(FT);
        mediator.loggedOut();
        assertEquals(List.of("board show FT", "board clear"), board.calls);
        assertEquals(List.of("FT", "-"), seen);
        assertEquals("Logged out", status.get(status.size() - 1));
    }
}
