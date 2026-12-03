package com.flowtrack.sprint;

import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.db.Jdbc;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcSprintRepository implements SprintRepository {

    private static final String SELECT = "SELECT id, project_id, name, goal, start_date, end_date, capacity_points, "
            + "committed_points, status FROM sprints";

    @Override
    public Sprint insert(Connection c, Sprint s) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO sprints (project_id, name, goal, start_date, end_date, "
                + "capacity_points, committed_points, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setLong(1, s.projectId());
            ps.setString(2, s.name());
            ps.setString(3, s.goal());
            Jdbc.setDate(ps, 4, s.startDate());
            Jdbc.setDate(ps, 5, s.endDate());
            ps.setInt(6, s.capacityPoints());
            Jdbc.setNullableInt(ps, 7, s.committedPoints());
            ps.setString(8, s.status().name());
            ps.executeUpdate();
        }
        return new Sprint(Jdbc.lastInsertId(c), s.projectId(), s.name(), s.goal(), s.startDate(), s.endDate(),
                s.capacityPoints(), s.committedPoints(), s.status());
    }

    @Override
    public void update(Connection c, Sprint s, Instant now) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE sprints SET name = ?, goal = ?, start_date = ?, end_date = ?, "
                + "capacity_points = ?, committed_points = ?, status = ?, "
                + "started_at = CASE WHEN ? = 'ACTIVE' AND started_at IS NULL THEN ? ELSE started_at END, "
                + "closed_at = CASE WHEN ? = 'CLOSED' AND closed_at IS NULL THEN ? ELSE closed_at END WHERE id = ?")) {
            ps.setString(1, s.name());
            ps.setString(2, s.goal());
            Jdbc.setDate(ps, 3, s.startDate());
            Jdbc.setDate(ps, 4, s.endDate());
            ps.setInt(5, s.capacityPoints());
            Jdbc.setNullableInt(ps, 6, s.committedPoints());
            ps.setString(7, s.status().name());
            ps.setString(8, s.status().name());
            Jdbc.setInstant(ps, 9, now);
            ps.setString(10, s.status().name());
            Jdbc.setInstant(ps, 11, now);
            ps.setLong(12, s.id());
            ps.executeUpdate();
        }
    }

    @Override
    public Optional<Sprint> findById(Connection c, long id) throws SQLException {
        List<Sprint> found = query(c, SELECT + " WHERE id = ?", id);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Override
    public List<Sprint> findByProject(Connection c, long projectId) throws SQLException {
        return query(c, SELECT + " WHERE project_id = ? ORDER BY start_date DESC, id DESC", projectId);
    }

    private static List<Sprint> query(Connection c, String sql, long param) throws SQLException {
        List<Sprint> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Sprint(rs.getLong("id"), rs.getLong("project_id"), rs.getString("name"), rs.getString("goal"),
                            Jdbc.getDate(rs, "start_date"), Jdbc.getDate(rs, "end_date"), rs.getInt("capacity_points"),
                            Jdbc.getNullableInt(rs, "committed_points"), SprintStatus.valueOf(rs.getString("status"))));
                }
            }
        }
        return result;
    }
}
