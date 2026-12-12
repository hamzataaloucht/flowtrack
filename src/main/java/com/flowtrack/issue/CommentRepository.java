package com.flowtrack.issue;

import com.flowtrack.api.Comment;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

// SQL only; the rules are in CommentService.
public interface CommentRepository {

    Comment insert(Connection c, Comment comment) throws SQLException;

    void updateBody(Connection c, long commentId, String body, java.time.Instant editedAt) throws SQLException;

    void delete(Connection c, long commentId) throws SQLException;

    Optional<Comment> findById(Connection c, long commentId) throws SQLException;

    // Oldest first.
    List<Comment> findByIssue(Connection c, long issueId) throws SQLException;
}
