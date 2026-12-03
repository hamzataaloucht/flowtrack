package com.flowtrack.query;

import com.flowtrack.db.Jdbc;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// The table saved_filters.
public final class JdbcSavedFilterRepository {

    private static final String SELECT = "SELECT id, owner_id, project_id, name, query_text, shared, created_at FROM saved_filters";

    public SavedFilter insert(Connection c, SavedFilter f) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO saved_filters (owner_id, project_id, name, query_text, "
                + "shared, created_at) VALUES (?, ?, ?, ?, ?, ?)")) {
            ps.setLong(1, f.ownerId());
            Jdbc.setNullableLong(ps, 2, f.projectId());
            ps.setString(3, f.name());
            ps.setString(4, f.queryText());
            Jdbc.setBoolean(ps, 5, f.shared());
            Jdbc.setInstant(ps, 6, f.createdAt());
            ps.executeUpdate();
        }
        return new SavedFilter(Jdbc.lastInsertId(c), f.ownerId(), f.projectId(), f.name(), f.queryText(), f.shared(), f.createdAt());
    }

    public void update(Connection c, SavedFilter f) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE saved_filters SET project_id = ?, name = ?, query_text = ?, shared = ? WHERE id = ?")) {
            Jdbc.setNullableLong(ps, 1, f.projectId());
            ps.setString(2, f.name());
            ps.setString(3, f.queryText());
            Jdbc.setBoolean(ps, 4, f.shared());
            ps.setLong(5, f.id());
            ps.executeUpdate();
        }
    }

    public void delete(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM saved_filters WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    public Optional<SavedFilter> findById(Connection c, long id) throws SQLException {
        List<SavedFilter> found = query(c, SELECT + " WHERE id = ?", id);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    // The user's own filters and the shared filters of others, for this project or for every project.
    public List<SavedFilter> findVisible(Connection c, long userId, long projectId) throws SQLException {
        return query(c, SELECT + " WHERE (owner_id = ? OR shared = 1) AND (project_id IS NULL OR project_id = ?) "
                + "ORDER BY name COLLATE NOCASE, id", userId, projectId);
    }

    public List<SavedFilter> findByOwner(Connection c, long ownerId) throws SQLException {
        return query(c, SELECT + " WHERE owner_id = ? ORDER BY name COLLATE NOCASE", ownerId);
    }

    private static List<SavedFilter> query(Connection c, String sql, Object... params) throws SQLException {
        List<SavedFilter> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new SavedFilter(rs.getLong("id"), rs.getLong("owner_id"), Jdbc.getNullableLong(rs, "project_id"),
                            rs.getString("name"), rs.getString("query_text"), Jdbc.getBoolean(rs, "shared"),
                            Jdbc.getInstant(rs, "created_at")));
                }
            }
        }
        return result;
    }
}
