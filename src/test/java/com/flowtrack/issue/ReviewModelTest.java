package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Project;
import com.flowtrack.api.Role;
import com.flowtrack.api.State;
import com.flowtrack.api.User;
import com.flowtrack.app.AppContext;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReviewModelTest {

    private AppContext ctx;
    private ReviewModel model;
    private User admin;
    private User amine;
    private User houssam;
    private Project ft;
    private Issue bug;

    @BeforeEach
    void setUp() {
        ctx = AppContext.inMemory(Clock.fixed(Instant.parse("2026-12-13T17:00:00Z"), ZoneOffset.UTC));
        ctx.firstStart();
        admin = ctx.users().authenticate("admin", "admin1234".toCharArray()).orElseThrow();
        amine = ctx.users().create("amine", "Amine", "password1".toCharArray(), Set.of(Role.DEVELOPER), admin);
        houssam = ctx.users().create("houssam", "Houssam", "password2".toCharArray(), Set.of(Role.REVIEWER), admin);
        ft = ctx.projects().create("FlowTrack", "FT", "", ctx.workflows().defaultWorkflowId(), admin);
        bug = ctx.issues().create(new NewIssueRequest(ft.id(), IssueType.BUG, "Crash", "", Priority.HIGH, amine.id(), 3,
                null, Set.of()), amine);
        model = new ReviewModel(ctx.reviews());
    }

    @AfterEach
    void tearDown() {
        ctx.close();
    }

    @Test
    void whoMayReview() {
        assertTrue(model.canReview(bug, houssam));
        assertTrue(model.canReview(bug, admin));
        assertFalse(model.canReview(bug, amine));
        assertEquals(Optional.of("Only a Reviewer or an Admin can review"), model.whyNot(bug, amine));
        assertEquals(Optional.empty(), model.whyNot(bug, houssam));
    }

    @Test
    void notOnYourOwnIssue() {
        Issue mine = ctx.issues().create(new NewIssueRequest(ft.id(), IssueType.TASK, "Docs", "", Priority.LOW,
                houssam.id(), 1, null, Set.of()), admin);
        assertFalse(model.canReview(mine, houssam));
        assertEquals(Optional.of("You cannot review an issue assigned to yourself"), model.whyNot(mine, houssam));
        assertEquals(Optional.of("You cannot review an issue assigned to yourself"),
                model.approve(mine.getId(), "", houssam));
    }

    @Test
    void approve_andTheSummary() {
        assertEquals("No review yet", model.summary(bug.getId()));
        assertEquals(Optional.empty(), model.approve(bug.getId(), "Looks good", houssam));
        assertEquals("1 approval", model.summary(bug.getId()));
        assertEquals(Optional.empty(), model.approve(bug.getId(), "", admin));
        assertEquals("2 approvals", model.summary(bug.getId()));
    }

    @Test
    void requestChanges_needsAComment() {
        assertEquals(Optional.of("Say what should change"), model.requestChanges(bug.getId(), " ", houssam));
        assertEquals(Optional.empty(), model.requestChanges(bug.getId(), "Add a test", houssam));
        assertEquals("0 approvals · changes requested", model.summary(bug.getId()));
        assertEquals(Optional.empty(), model.approve(bug.getId(), "Fixed", houssam));
        assertEquals("1 approval", model.summary(bug.getId()));
    }

    @Test
    void anApprovedReview_letsTheReviewerCloseTheIssue() {
        List<State> states = ctx.workflowEngine().states(ft.workflowId());
        ctx.issues().moveTo(bug.getId(), states.get(1).id(), amine);
        ctx.issues().moveTo(bug.getId(), states.get(2).id(), amine);
        assertFalse(ctx.workflowEngine().check(ctx.issues().findById(bug.getId()).orElseThrow(), states.get(3).id(),
                houssam).allowed());
        model.approve(bug.getId(), "ok", houssam);
        assertTrue(ctx.workflowEngine().check(ctx.issues().findById(bug.getId()).orElseThrow(), states.get(3).id(),
                houssam).allowed());
        assertEquals(Optional.of("Amine is not allowed to review"), model.approve(bug.getId(), "", amine));
    }
}
