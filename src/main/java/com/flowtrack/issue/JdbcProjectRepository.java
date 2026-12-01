package com.flowtrack.issue;

import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.Project;
import com.flowtrack.db.Jdbc;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcProjectRepository implements ProjectRepository {

    private static final String COLUMNS = "SELECT id, project_key, name, description, workflow_id, lead_id, created_at FROM projects";

    @Override
    public Project insert(Connection c, Project p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO projects (project_key, name, description, workflow_id, "
                + "lead_id, created_at) VALUES (?, ?, ?, ?, ?, ?)")) {
            ps.setString(1, p.key());
            ps.setString(2, p.name());
            ps.setString(3, p.description());
            ps.setLong(4, p.workflowId());
            ps.setLong(5, p.leadId());
            Jdbc.setInstant(ps, 6, p.createdAt());
            ps.executeUpdate();
        }
        return new Project(Jdbc.lastInsertId(c), p.key(), p.name(), p.description(), p.workflowId(), p.leadId(), p.createdAt());
    }

    @Override
    public Optional<Project> findById(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(COLUMNS + " WHERE id = ?")) {
            ps.setLong(1, id);
            return one(ps);
        }
    }

    @Override
    public Optional<Project> findByKey(Connection c, String key) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(COLUMNS + " WHERE project_key = ?")) {
            ps.setString(1, key);
            return one(ps);
        }
    }

    @Override
    public List<Project> findAll(Connection c) throws SQLException {
        List<Project> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(COLUMNS + " ORDER BY name COLLATE NOCASE");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
        }
        return result;
    }

    // Reads the counter and adds one, in the caller's transaction, so two issues never get the same key.
    @Override
    public int nextIssueNumber(Connection c, long projectId) throws SQLException {
        int number;
        try (PreparedStatement ps = c.prepareStatement("SELECT next_issue_number FROM projects WHERE id = ?")) {
            ps.setLong(1, projectId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw NotFoundException.of("Project", projectId);
                }
                number = rs.getInt(1);
            }
        }
        try (PreparedStatement ps = c.prepareStatement("UPDATE projects SET next_issue_number = ? WHERE id = ?")) {
            ps.setInt(1, number + 1);
            ps.setLong(2, projectId);
            ps.executeUpdate();
        }
        return number;
    }

    private static Optional<Project> one(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(map(rs)) : Optional.empty();
        }
    }

    private static Project map(ResultSet rs) throws SQLException {
        return new Project(rs.getLong("id"), rs.getString("project_key"), rs.getString("name"), rs.getString("description"),
                rs.getLong("workflow_id"), rs.getLong("lead_id"), Jdbc.getInstant(rs, "created_at"));
    }
}
