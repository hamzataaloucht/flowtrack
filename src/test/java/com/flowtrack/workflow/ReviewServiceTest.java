package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.db.Jdbc;
import com.flowtrack.testutil.InMemoryIssueService;
import com.flowtrack.testutil.TestDb;
import java.sql.PreparedStatement;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Reviews stored with JdbcReviewRepository in a real database; issues come from InMemoryIssueService.
class ReviewServiceTest {

    private TestDb t;
    private ReviewService service;
    private User houssam;
    private User yahya;
    private User amine;
    private long issueId;

    @BeforeEach
    void setUp() {
        t = TestDb.fresh();
        amine = new User(t.user("amine", Role.DEVELOPER), "amine", "Amine", Set.of(Role.DEVELOPER), true);
        houssam = new User(t.user("houssam", Role.REVIEWER), "houssam", "Houssam", Set.of(Role.REVIEWER), true);
        yahya = new User(t.user("yahya", Role.REVIEWER), "yahya", "Yahya", Set.of(Role.REVIEWER), true);
        long wf = t.workflow("Scrum", "To Do", "Done");
        long project = t.project("FT", wf, amine.id());
        issueId = t.database().inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO issues (project_id, issue_key, type, title, state_id, reporter_id, "
                    + "created_at, updated_at) VALUES (?, 'FT-1', 'BUG', 't', ?, ?, 'x', 'x')")) {
                ps.setLong(1, project);
                ps.setLong(2, t.stateIds(wf).get(0));
                ps.setLong(3, amine.id());
                ps.executeUpdate();
            }
            return Jdbc.lastInsertId(c);
        });
        InMemoryIssueService issues = new InMemoryIssueService();
        issues.add(Issue.builder().id(issueId).projectId(project).title("t").assigneeId(yahya.id()).build());
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        service = new ReviewService(new JdbcReviewRepository(t.database()), issues, clock);
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    @Test
    void submitIsStoredAndCounted() {
        Review r = service.submit(issueId, ReviewDecision.APPROVED, "Looks good", houssam);
        assertTrue(r.id() > 0);
        assertEquals(1, service.reviewsOf(issueId).size());
        assertEquals(1, service.approvalCount(issueId));
        assertFalse(service.hasOpenChangeRequest(issueId));
    }

    @Test
    void latestReviewOfEachReviewerCounts() {
        service.submit(issueId, ReviewDecision.APPROVED, "", houssam);
        service.submit(issueId, ReviewDecision.CHANGES_REQUESTED, "Missing test", houssam);
        assertEquals(0, service.approvalCount(issueId));
        assertTrue(service.hasOpenChangeRequest(issueId));
        assertEquals(2, t.count("reviews"));
    }

    @Test
    void needsTheReviewPermission() {
        assertThrows(PermissionDeniedException.class, () -> service.submit(issueId, ReviewDecision.APPROVED, "", amine));
    }

    @Test
    void ownIssueIsRefused() {
        PermissionDeniedException e = assertThrows(PermissionDeniedException.class,
                () -> service.submit(issueId, ReviewDecision.APPROVED, "", yahya));
        assertEquals("You cannot review an issue assigned to yourself", e.getMessage());
    }

    @Test
    void changeRequestNeedsAComment() {
        assertThrows(ValidationException.class, () -> service.submit(issueId, ReviewDecision.CHANGES_REQUESTED, " ", houssam));
    }
}
