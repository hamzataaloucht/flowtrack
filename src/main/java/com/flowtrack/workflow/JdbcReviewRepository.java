package com.flowtrack.workflow;

import com.flowtrack.db.Database;
import com.flowtrack.db.Jdbc;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public final class JdbcReviewRepository implements ReviewRepository {

    private final Database db;

    public JdbcReviewRepository(Database db) {
        this.db = db;
    }

    @Override
    public Review insert(Review r) {
        long id = db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO reviews (issue_id, reviewer_id, decision, comment, created_at) VALUES (?, ?, ?, ?, ?)")) {
                ps.setLong(1, r.issueId());
                ps.setLong(2, r.reviewerId());
                ps.setString(3, r.decision().name());
                ps.setString(4, r.comment());
                Jdbc.setInstant(ps, 5, r.createdAt());
                ps.executeUpdate();
            }
            return Jdbc.lastInsertId(c);
        });
        return new Review(id, r.issueId(), r.reviewerId(), r.decision(), r.comment(), r.createdAt());
    }

    @Override
    public List<Review> findByIssue(long issueId) {
        return db.withConnection(c -> {
            List<Review> result = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT id, reviewer_id, decision, comment, created_at "
                    + "FROM reviews WHERE issue_id = ? ORDER BY created_at, id")) {
                ps.setLong(1, issueId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        result.add(new Review(rs.getLong("id"), issueId, rs.getLong("reviewer_id"),
                                ReviewDecision.valueOf(rs.getString("decision")), rs.getString("comment"),
                                Jdbc.getInstant(rs, "created_at")));
                    }
                }
            }
            return result;
        });
    }
}
