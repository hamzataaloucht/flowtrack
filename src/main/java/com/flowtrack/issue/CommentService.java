package com.flowtrack.issue;

import com.flowtrack.api.Action;
import com.flowtrack.api.Comment;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.Permissions;
import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.db.Database;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

/*
 * Comments under an issue. Everybody with COMMENT can write one; only the author can edit it,
 * and only the author or an admin can delete it.
 */
public final class CommentService {

    static final int MAX_LENGTH = 2000;

    private final Database db;
    private final CommentRepository comments;
    private final IssueService issues;
    private final Clock clock;

    public CommentService(Database db, CommentRepository comments, IssueService issues, Clock clock) {
        this.db = db;
        this.comments = comments;
        this.issues = issues;
        this.clock = clock;
    }

    public Comment add(long issueId, String body, User author) {
        Permissions.require(author, Action.COMMENT);
        if (issues.findById(issueId).isEmpty()) {
            throw new NotFoundException("Issue " + issueId + " does not exist");
        }
        String text = check(body);
        return db.inTransaction(c -> comments.insert(c, new Comment(0, issueId, author.id(), text, clock.instant(), null)));
    }

    public Comment edit(long commentId, String body, User author) {
        Comment old = get(commentId);
        if (old.authorId() != author.id()) {
            throw new PermissionDeniedException(Action.COMMENT, "Only the author can edit a comment");
        }
        String text = check(body);
        Instant now = clock.instant();
        db.inTransaction(c -> {
            comments.updateBody(c, commentId, text, now);
            return null;
        });
        return new Comment(old.id(), old.issueId(), old.authorId(), text, old.createdAt(), now);
    }

    public void delete(long commentId, User actor) {
        Comment old = get(commentId);
        if (old.authorId() != actor.id() && !actor.roles().contains(Role.ADMIN)) {
            throw new PermissionDeniedException(Action.COMMENT, "Only the author or an admin can delete a comment");
        }
        db.inTransaction(c -> {
            comments.delete(c, commentId);
            return null;
        });
    }

    // Oldest first, like a conversation.
    public List<Comment> commentsOf(long issueId) {
        return db.withConnection(c -> comments.findByIssue(c, issueId));
    }

    private Comment get(long commentId) {
        return db.withConnection(c -> comments.findById(c, commentId))
                .orElseThrow(() -> new NotFoundException("Comment " + commentId + " does not exist"));
    }

    private static String check(String body) {
        String text = body == null ? "" : body.strip();
        if (text.isEmpty()) {
            throw new ValidationException("A comment cannot be empty");
        }
        if (text.length() > MAX_LENGTH) {
            throw new ValidationException("A comment has at most " + MAX_LENGTH + " characters (this one has "
                    + text.length() + ")");
        }
        return text;
    }
}
