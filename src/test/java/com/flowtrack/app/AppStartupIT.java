package com.flowtrack.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Project;
import com.flowtrack.api.QuerySyntaxException;
import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.query.SavedFilter;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/*
 * Acceptance scenario of the application shell, without JavaFX: what MainApp and MainWindow do,
 * on the real services. First start, login, demo project, search, a shared filter, logout.
 */
class AppStartupIT {

    private AppContext ctx;
    private final List<String> status = new ArrayList<>();
    private final List<String> board = new ArrayList<>();
    private List<Project> shownProjects = List.of();
    private ScreenMediator mediator;

    @BeforeEach
    void setUp() {
        ctx = AppContext.inMemory(Clock.fixed(Instant.parse("2026-12-04T09:00:00Z"), ZoneOffset.UTC));
        ScreenMediator.BoardPanel boardPanel = new ScreenMediator.BoardPanel() {
            @Override
            public void showProject(Project project) {
                board.add("show " + project.key());
            }

            @Override
            public void showOnly(Set<Long> issueIds) {
                board.add(issueIds == null ? "all" : "only " + issueIds.size());
            }

            @Override
            public void clear() {
                board.add("clear");
            }
        };
        ScreenMediator.SearchPanel searchPanel = new ScreenMediator.SearchPanel() {
            @Override
            public void setProject(Project project) {
            }

            @Override
            public void clear() {
            }
        };
        mediator = new ScreenMediator(p -> shownProjects = p,
                new ProjectViews(List.of(boardPanel, ProjectViews.following(p -> { }))), searchPanel, status::add);
    }

    @AfterEach
    void tearDown() {
        ctx.close();
    }

    private String lastStatus() {
        return status.get(status.size() - 1);
    }

    @Test
    void firstDayWithFlowTrack() {
        // MainApp.start
        assertTrue(ctx.firstStart());
        LoginModel login = new LoginModel(ctx.users(), ctx.session(), ctx.clock());
        assertEquals(Optional.of("Wrong username or password"), login.login("admin", "admin".toCharArray()));
        assertEquals(Optional.empty(), login.login("admin", "admin1234".toCharArray()));
        User admin = ctx.session().currentUser();

        // MainApp.showMain
        assertTrue(new DemoData(ctx.projects(), ctx.issues(), ctx.workflows()).createIfEmpty(admin));
        mediator.loggedIn(admin, ctx.projects().findAll());
        assertEquals(1, shownProjects.size());
        Project ft = mediator.currentProject();
        assertEquals("FT", ft.key());
        assertEquals(List.of("show FT"), board);
        assertEquals("FT – FlowTrack", lastStatus());

        // the search bar
        List<Issue> urgent = ctx.search().search("priority >= high", ft.id(), admin);
        mediator.searchFinished(urgent);
        assertEquals("2 issues found", lastStatus());
        assertEquals("only 2", board.get(board.size() - 1));
        assertTrue(ctx.search().validate("priority >>> high", ft.id(), admin).isPresent());
        try {
            ctx.search().search("priority >>> high", ft.id(), admin);
        } catch (QuerySyntaxException e) {
            mediator.error(e.getMessage());
        }
        assertFalse(lastStatus().isEmpty());
        mediator.searchCleared();
        assertEquals("all", board.get(board.size() - 1));

        // a shared filter is visible to a colleague
        ctx.savedFilters().save("Urgent", "priority >= high", ft.id(), true, admin);
        ctx.savedFilters().save("Mine", "assignee = me", ft.id(), false, admin);
        User hamza = ctx.users().create("hamza", "Hamza", "password1".toCharArray(), Set.of(Role.DEVELOPER), admin);
        assertEquals(List.of("Urgent"),
                ctx.savedFilters().visibleTo(hamza, ft.id()).stream().map(SavedFilter::name).toList());
        assertEquals(2, ctx.savedFilters().visibleTo(admin, ft.id()).size());

        // logout
        mediator.loggedOut();
        login.logout();
        assertFalse(ctx.session().isLoggedIn());
        assertNull(mediator.currentProject());
        assertEquals("clear", board.get(board.size() - 1));
        assertEquals("Logged out", lastStatus());

        // the next start finds everything again and creates nothing twice
        assertFalse(ctx.firstStart());
        assertFalse(new DemoData(ctx.projects(), ctx.issues(), ctx.workflows()).createIfEmpty(admin));
        assertEquals(Optional.empty(), login.login("hamza", "password1".toCharArray()));
        assertEquals("FlowTrack - Hamza", AppInfo.windowTitle(ctx.session().currentUser().displayName()));
    }
}
