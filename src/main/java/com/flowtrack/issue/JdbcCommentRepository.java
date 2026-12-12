package com.flowtrack.issue;

import com.flowtrack.api.Comment;
import com.flowtrack.db.Jdbc;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// The comments table of migration V001 (it was there from the start, now it is used).
public final class JdbcCommentRepository implements CommentRepository {

    private static final String COLUMNS = "id, issue_id, author_id, body, created_at, edited_at";

    @Override
    public Comment insert(Connection c, Comment comment) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO comments (issue_id, author_id, body, created_at) VALUES (?, ?, ?, ?)")) {
            ps.setLong(1, comment.issueId());
            ps.setLong(2, comment.authorId());
            ps.setString(3, comment.body());
            Jdbc.setInstant(ps, 4, comment.createdAt());
            ps.executeUpdate();
        }
        return new Comment(Jdbc.lastInsertId(c), comment.issueId(), comment.authorId(), comment.body(),
                comment.createdAt(), null);
    }

    @Override
    public void updateBody(Connection c, long commentId, String body, Instant editedAt) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE comments SET body = ?, edited_at = ? WHERE id = ?")) {
            ps.setString(1, body);
            Jdbc.setInstant(ps, 2, editedAt);
            ps.setLong(3, commentId);
            ps.executeUpdate();
        }
    }

    @Override
    public void delete(Connection c, long commentId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM comments WHERE id = ?")) {
            ps.setLong(1, commentId);
            ps.executeUpdate();
        }
    }

    @Override
    public Optional<Comment> findById(Connection c, long commentId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLUMNS + " FROM comments WHERE id = ?")) {
            ps.setLong(1, commentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(read(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public List<Comment> findByIssue(Connection c, long issueId) throws SQLException {
        List<Comment> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT " + COLUMNS + " FROM comments WHERE issue_id = ? ORDER BY created_at, id")) {
            ps.setLong(1, issueId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(read(rs));
                }
            }
        }
        return result;
    }

    private static Comment read(ResultSet rs) throws SQLException {
        String edited = rs.getString("edited_at");
        return new Comment(rs.getLong("id"), rs.getLong("issue_id"), rs.getLong("author_id"), rs.getString("body"),
                Jdbc.getInstant(rs, "created_at"), edited == null ? null : Jdbc.toInstant(edited));
    }
}
