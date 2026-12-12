package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Comment;
import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Project;
import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.app.AppContext;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CommentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-12T09:00:00Z");

    private AppContext ctx;
    private CommentService comments;
    private User admin;
    private User amine;
    private User sara;
    private Issue bug;

    @BeforeEach
    void setUp() {
        ctx = AppContext.inMemory(Clock.fixed(NOW, ZoneOffset.UTC));
        ctx.firstStart();
        admin = ctx.users().authenticate("admin", "admin1234".toCharArray()).orElseThrow();
        amine = ctx.users().create("amine", "Amine", "password1".toCharArray(), Set.of(Role.DEVELOPER), admin);
        sara = ctx.users().create("sara", "Sara", "password2".toCharArray(), Set.of(Role.REPORTER), admin);
        Project ft = ctx.projects().create("FlowTrack", "FT", "", ctx.workflows().defaultWorkflowId(), admin);
        bug = ctx.issues().create(new NewIssueRequest(ft.id(), IssueType.BUG, "Crash", "", Priority.HIGH, null, null,
                null, Set.of()), amine);
        comments = new CommentService(ctx.database(), new JdbcCommentRepository(), ctx.issues(), ctx.clock());
    }

    @AfterEach
    void tearDown() {
        ctx.close();
    }

    @Test
    void add_storesTheTrimmedText() {
        Comment c = comments.add(bug.getId(), "  I can reproduce it on Windows.  ", amine);
        assertEquals("I can reproduce it on Windows.", c.body());
        assertEquals(amine.id(), c.authorId());
        assertEquals(NOW, c.createdAt());
        assertFalse(c.isEdited());
        assertEquals(List.of(c), comments.commentsOf(bug.getId()));
    }

    @Test
    void commentsComeOldestFirst() {
        Comment first = comments.add(bug.getId(), "first", amine);
        Comment second = comments.add(bug.getId(), "second", sara);
        assertEquals(List.of(first.id(), second.id()), comments.commentsOf(bug.getId()).stream().map(Comment::id).toList());
        assertTrue(comments.commentsOf(999).isEmpty());
    }

    @Test
    void emptyOrTooLong_isRefused() {
        assertEquals(List.of("A comment cannot be empty"),
                assertThrows(ValidationException.class, () -> comments.add(bug.getId(), "   ", amine)).errors());
        assertThrows(ValidationException.class, () -> comments.add(bug.getId(), null, amine));
        String tooLong = "x".repeat(CommentService.MAX_LENGTH + 1);
        assertEquals(List.of("A comment has at most 2000 characters (this one has 2001)"),
                assertThrows(ValidationException.class, () -> comments.add(bug.getId(), tooLong, amine)).errors());
        assertEquals(2000, comments.add(bug.getId(), "y".repeat(2000), amine).body().length());
    }

    @Test
    void unknownIssue_isRefused() {
        assertThrows(NotFoundException.class, () -> comments.add(999, "hello", amine));
    }

    @Test
    void onlyTheAuthorEdits() {
        Comment c = comments.add(bug.getId(), "Fixed in 1.0.1", amine);
        assertThrows(PermissionDeniedException.class, () -> comments.edit(c.id(), "hacked", sara));
        Comment edited = comments.edit(c.id(), "Fixed in 1.0.2", amine);
        assertEquals("Fixed in 1.0.2", edited.body());
        assertTrue(edited.isEdited());
        Comment stored = comments.commentsOf(bug.getId()).get(0);
        assertEquals("Fixed in 1.0.2", stored.body());
        assertEquals(NOW, stored.editedAt());
        assertThrows(NotFoundException.class, () -> comments.edit(999, "x", amine));
    }

    @Test
    void theAuthorOrAnAdminDeletes() {
        Comment mine = comments.add(bug.getId(), "mine", sara);
        Comment other = comments.add(bug.getId(), "other", sara);
        assertThrows(PermissionDeniedException.class, () -> comments.delete(mine.id(), amine));
        comments.delete(mine.id(), sara);
        comments.delete(other.id(), admin);
        assertTrue(comments.commentsOf(bug.getId()).isEmpty());
    }

    @Test
    void aStoredCommentReadsBackTheSame() {
        Comment c = comments.add(bug.getId(), "hello", sara);
        Comment back = comments.commentsOf(bug.getId()).get(0);
        assertEquals(c, back);
        assertNull(back.editedAt());
    }
}
