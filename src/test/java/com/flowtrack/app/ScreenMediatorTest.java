package com.flowtrack.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Project;
import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ScreenMediatorTest {

    private final List<String> calls = new ArrayList<>();
    private final ScreenMediator mediator = new ScreenMediator(
            projects -> calls.add("projects " + projects.size()),
            new ScreenMediator.BoardPanel() {
                public void showProject(Project p) { calls.add("board " + p.key()); }
                public void showOnly(Set<Long> ids) { calls.add("board only " + (ids == null ? "all" : ids.size())); }
                public void clear() { calls.add("board clear"); }
            },
            new ScreenMediator.SearchPanel() {
                public void setProject(Project p) { calls.add("search " + p.key()); }
                public void clear() { calls.add("search clear"); }
            },
            message -> calls.add("status " + message));

    private final Project ft = new Project(1, "FT", "FlowTrack", "", 1, 1, Instant.EPOCH);
    private final Project ot = new Project(2, "OT", "Other", "", 1, 1, Instant.EPOCH);
    private final User amine = new User(3, "amine", "Amine", Set.of(Role.DEVELOPER), true);

    @Test
    void loginShowsProjectsAndOpensTheFirst() {
        mediator.loggedIn(amine, List.of(ft, ot));
        assertEquals(List.of("projects 2", "status Welcome, Amine", "board FT", "search FT", "status FT – FlowTrack"), calls);
        assertEquals(ft, mediator.currentProject());
    }

    @Test
    void searchResultsFilterTheBoard() {
        mediator.projectSelected(ft);
        calls.clear();
        mediator.searchFinished(List.of(Issue.builder().id(4).build(), Issue.builder().id(5).build()));
        mediator.searchCleared();
        assertEquals(List.of("board only 2", "status 2 issues found", "board only all", "status FT – FlowTrack"), calls);
    }

    @Test
    void logoutClearsEverything() {
        mediator.projectSelected(ot);
        calls.clear();
        mediator.loggedOut();
        assertEquals(List.of("board clear", "search clear", "projects 0", "status Logged out"), calls);
        assertNull(mediator.currentProject());
    }

    @Test
    void info_replacesAnOldError() {
        mediator.error("The query is not valid");
        mediator.info("Filter 'Urgent' saved");
        mediator.info(null);
        assertEquals(List.of("status The query is not valid", "status Filter 'Urgent' saved", "status "), calls);
    }
}
