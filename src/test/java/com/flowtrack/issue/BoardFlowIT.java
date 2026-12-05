package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Project;
import com.flowtrack.api.Role;
import com.flowtrack.api.State;
import com.flowtrack.api.Transition;
import com.flowtrack.api.User;
import com.flowtrack.app.AppContext;
import com.flowtrack.workflow.ReviewDecision;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/*
 * Acceptance scenario of the board, on the real services (in-memory database):
 * a developer creates a bug, drags it through the Scrum workflow, the rules stop him
 * where they should, a reviewer approves it and closes it.
 */
class BoardFlowIT {

    private AppContext ctx;
    private User amine;
    private User houssam;
    private Project ft;
    private List<State> columns;

    @BeforeEach
    void setUp() {
        ctx = AppContext.inMemory(Clock.fixed(Instant.parse("2026-12-04T09:00:00Z"), ZoneOffset.UTC));
        ctx.firstStart();
        User admin = ctx.users().authenticate("admin", "admin1234".toCharArray()).orElseThrow();
        amine = ctx.users().create("amine", "Amine Abdellaoui", "password1".toCharArray(), Set.of(Role.DEVELOPER), admin);
        houssam = ctx.users().create("houssam", "Houssam", "password2".toCharArray(), Set.of(Role.REVIEWER), admin);
        ft = ctx.projects().create("FlowTrack", "FT", "", ctx.workflows().defaultWorkflowId(), admin);
        columns = ctx.workflowEngine().states(ft.workflowId());
    }

    @AfterEach
    void tearDown() {
        ctx.close();
    }

    private BoardController as(User user) {
        ctx.session().login(user);
        return new BoardController(ctx.issues(), ctx.session());
    }

    private long column(String name) {
        return columns.stream().filter(s -> s.name().equals(name)).findFirst().orElseThrow().id();
    }

    private List<String> cardsIn(BoardModel board, String columnName) {
        return board.columns().stream().filter(c -> c.state().name().equals(columnName)).findFirst().orElseThrow()
                .cards().stream().map(Issue::getKey).toList();
    }

    @Test
    void aBugGoesFromToDoToDone() {
        // Amine fills the "new issue" form
        IssueFormModel form = new IssueFormModel();
        form.setTitle("Crash when the board is empty");
        form.setType(IssueType.BUG);
        form.setPriority(Priority.HIGHEST);
        assertTrue(form.errors().isEmpty());
        Issue bug = ctx.issues().create(form.toRequest(ft.id()), amine);

        BoardModel board = new BoardModel(ctx.workflowEngine(), ctx.issues(), ft);
        ctx.issues().addListener(board);
        assertEquals(List.of("FT-1"), cardsIn(board, "To Do"));
        assertEquals("To Do · 1", ColumnHeader.of(board.columns().get(0)));

        // nobody is assigned: the Start rule refuses the drop
        BoardController.DropResult refused = as(amine).drop(bug.getId(), column("In Progress"));
        assertFalse(refused.moved());
        assertEquals(List.of("Field 'Assignee' must be filled"), refused.messages());

        // he assigns himself and gives 3 points, then the drops work
        IssueFormModel edit = IssueFormModel.of(ctx.issues().findById(bug.getId()).orElseThrow());
        edit.setAssigneeId(amine.id());
        edit.setStoryPoints("3");
        ctx.issues().update(edit.applyTo(ctx.issues().findById(bug.getId()).orElseThrow()), amine);
        assertTrue(as(amine).drop(bug.getId(), column("In Progress")).moved());
        assertEquals(List.of("FT-1"), cardsIn(board, "In Progress"));
        assertTrue(as(amine).drop(bug.getId(), column("In Review")).moved());

        // a developer cannot approve, and there is no approved review yet
        BoardController.DropResult notYet = as(amine).drop(bug.getId(), column("Done"));
        assertFalse(notYet.moved());
        assertEquals(2, notYet.messages().size());
        assertTrue(notYet.messages().contains("Needs 1 approved review (has 0)"));

        // Houssam reviews and approves, then closes it
        ctx.reviews().submit(bug.getId(), ReviewDecision.APPROVED, "Fix is fine", houssam);
        assertTrue(as(houssam).drop(bug.getId(), column("Done")).moved());
        assertEquals(List.of("FT-1"), cardsIn(board, "Done"));
        assertEquals("1 issue · 1 done (100%)", ColumnHeader.totals(board.columns()));

        Issue done = ctx.issues().findById(bug.getId()).orElseThrow();
        assertTrue(done.isResolved());

        // the side panel tells the whole story and only offers "Reopen"
        IssueDetailsService details = new IssueDetailsService(ctx.issues(), ctx.history(), ctx.workflowEngine(),
                id -> ctx.displayName(id));
        IssueDetails d = details.details(bug.getId(), houssam);
        assertEquals("Done", d.stateName());
        assertEquals("Amine Abdellaoui", d.assignee());
        assertEquals(List.of("Reopen"), d.moves().stream().map(Transition::name).toList());
        assertTrue(d.history().size() >= 5);

        // and the CSV export has the final state
        String csv = new IssueCsvExporter(ctx.workflowEngine(), id -> ctx.displayName(id))
                .export(ctx.issues().findByProject(ft.id()));
        assertTrue(csv.contains("FT-1,Bug,Crash when the board is empty,Highest,Done,Amine Abdellaoui,3,"));
    }

    @Test
    void aReporterEditsHerOwnIssue_butNotTheOthers() {
        User admin = ctx.users().findByUsername("admin").orElseThrow();
        User sara = ctx.users().create("sara", "Sara", "password3".toCharArray(), Set.of(Role.REPORTER), admin);
        User omar = ctx.users().create("omar", "Omar", "password4".toCharArray(), Set.of(Role.REPORTER), admin);
        IssueFormModel form = new IssueFormModel();
        form.setTitle("Typo on the login screen");
        Issue issue = ctx.issues().create(form.toRequest(ft.id()), sara);
        assertEquals("FT-1", issue.getKey());

        IssueFormModel edit = IssueFormModel.of(issue);
        edit.setTitle("Typo on the login and logout screens");
        assertEquals("Typo on the login and logout screens", ctx.issues().update(edit.applyTo(issue), sara).getTitle());

        Issue latest = ctx.issues().findById(issue.getId()).orElseThrow();
        edit.setTitle("Not my issue");
        Issue changed = edit.applyTo(latest);
        assertThrows(PermissionDeniedException.class, () -> ctx.issues().update(changed, omar));
        assertEquals("Typo on the login and logout screens", ctx.issues().findById(issue.getId()).orElseThrow().getTitle());
    }
}
