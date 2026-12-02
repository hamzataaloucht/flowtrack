package com.flowtrack.issue;

import com.flowtrack.api.HistoryEntry;
import com.flowtrack.api.HistoryField;
import com.flowtrack.db.Jdbc;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class JdbcHistoryRepository implements HistoryRepository {

    @Override
    public HistoryEntry insert(Connection c, HistoryEntry e) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO issue_history (issue_id, user_id, field, old_value, "
                + "new_value, changed_at) VALUES (?, ?, ?, ?, ?, ?)")) {
            ps.setLong(1, e.issueId());
            ps.setLong(2, e.userId());
            ps.setString(3, e.field().dbName());
            ps.setString(4, e.oldValue());
            ps.setString(5, e.newValue());
            Jdbc.setInstant(ps, 6, e.changedAt());
            ps.executeUpdate();
        }
        return new HistoryEntry(Jdbc.lastInsertId(c), e.issueId(), e.userId(), e.field(), e.oldValue(), e.newValue(), e.changedAt());
    }

    @Override
    public List<HistoryEntry> findByIssue(Connection c, long issueId) throws SQLException {
        List<HistoryEntry> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id, user_id, field, old_value, new_value, changed_at "
                + "FROM issue_history WHERE issue_id = ? ORDER BY changed_at, id")) {
            ps.setLong(1, issueId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new HistoryEntry(rs.getLong("id"), issueId, rs.getLong("user_id"),
                            HistoryField.fromDbName(rs.getString("field")), rs.getString("old_value"),
                            rs.getString("new_value"), Jdbc.getInstant(rs, "changed_at")));
                }
            }
        }
        return result;
    }
}
