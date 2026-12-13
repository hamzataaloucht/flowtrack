package com.flowtrack.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Project;
import com.flowtrack.api.State;
import com.flowtrack.api.User;
import com.flowtrack.api.WorkflowSummary;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// The whole real graph on an in-memory database: if a wire is missing, these tests fail.
class AppContextTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-03T09:00:00Z"), ZoneOffset.UTC);

    private AppContext ctx;

    @BeforeEach
    void open() {
        ctx = AppContext.inMemory(CLOCK);
    }

    @AfterEach
    void close() {
        ctx.close();
    }

    private User admin() {
        ctx.firstStart();
        return ctx.users().authenticate("admin", "admin1234".toCharArray()).orElseThrow();
    }

    @Test
    void firstStart_installsTheWorkflowsAndTheAdmin_once() {
        assertTrue(ctx.firstStart());
        assertFalse(ctx.firstStart());
        List<WorkflowSummary> all = ctx.workflows().all();
        assertEquals(2, all.size());
        assertEquals(1, ctx.users().findAll().size());
        assertTrue(all.stream().anyMatch(w -> w.id() == ctx.workflows().defaultWorkflowId()));
    }

    @Test
    void theAdminCanLogIn() {
        User admin = admin();
        assertEquals("admin", admin.username());
        ctx.session().login(admin);
        assertTrue(ctx.session().isLoggedIn());
    }

    @Test
    void anIssueGoesThroughTheRealServices() {
        User admin = admin();
        Project ft = ctx.projects().create("FlowTrack", "FT", "", ctx.workflows().defaultWorkflowId(), admin);
        Issue bug = ctx.issues().create(new NewIssueRequest(ft.id(), IssueType.BUG, "Crash on start", "", Priority.HIGH,
                admin.id(), 3, null, Set.of()), admin);

        List<State> columns = ctx.workflowEngine().states(ft.workflowId());
        assertEquals("FT-1", bug.getKey());
        assertEquals(columns.get(0).id(), bug.getStateId());

        Issue moved = ctx.issues().moveTo(bug.getId(), columns.get(1).id(), admin);
        assertEquals(columns.get(1).id(), moved.getStateId());
        assertEquals(2, ctx.history().historyOf(bug.getId()).size());
        assertEquals(List.of(moved.getId()),
                ctx.search().search("type = bug AND assignee = me", ft.id(), admin).stream().map(Issue::getId).toList());
    }

    @Test
    void workflowService_givesCopies_soNobodyChangesTheCachedWorkflow() {
        admin();
        long id = ctx.workflows().defaultWorkflowId();
        assertTrue(ctx.workflows().get(id) != ctx.workflows().get(id));
        assertEquals(ctx.workflows().get(id).getName(), ctx.workflows().get(id).getName());
    }

    @Test
    void namesAndInitials_forTheCards() {
        User admin = admin();
        assertEquals("Administrator", ctx.displayName(admin.id()));
        assertEquals("", ctx.displayName(null));
        assertEquals("AD", ctx.initials(admin.id()));
        assertEquals("?", ctx.initials(999));
        assertEquals("user #999", ctx.displayName(999L));
    }

    @Test
    void reportsAndSprints_areWired() {
        User admin = admin();
        Project ft = ctx.projects().create("FlowTrack", "FT", "", ctx.workflows().defaultWorkflowId(), admin);
        assertEquals(ft, ctx.project(ft.id()));
        assertTrue(ctx.sprints().findByProject(ft.id()).isEmpty());
        assertTrue(ctx.velocityReport().generate(ft.id()).isEmpty());
        assertTrue(ctx.progressReport().generate(ft.id()).isEmpty());
        assertTrue(ctx.savedFilters().visibleTo(admin, ft.id()).isEmpty());
        assertTrue(ctx.reviews().reviewsOf(1).isEmpty());
        assertEquals(CLOCK, ctx.clock());
        assertTrue(ctx.database().url().startsWith("jdbc:sqlite:"));
    }

    @Test
    void comments_areWired() {
        User admin = admin();
        Project ft = ctx.projects().create("FlowTrack", "FT", "", ctx.workflows().defaultWorkflowId(), admin);
        Issue bug = ctx.issues().create(new NewIssueRequest(ft.id(), IssueType.BUG, "Crash", "", Priority.HIGH, null,
                null, null, Set.of()), admin);
        ctx.comments().add(bug.getId(), "Looking at it", admin);
        assertEquals(List.of("Looking at it"),
                ctx.comments().commentsOf(bug.getId()).stream().map(com.flowtrack.api.Comment::body).toList());
    }
}
