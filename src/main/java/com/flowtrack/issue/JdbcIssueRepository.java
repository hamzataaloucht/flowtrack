package com.flowtrack.issue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.Priority;
import com.flowtrack.db.Jdbc;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

public final class JdbcIssueRepository implements IssueRepository {

    private static final String SELECT = "SELECT id, project_id, issue_key, type, title, description, priority, state_id, "
            + "reporter_id, assignee_id, component_id, sprint_id, story_points, created_at, updated_at, resolved_at FROM issues";

    @Override
    public Issue insert(Connection c, Issue issue) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO issues (project_id, issue_key, type, title, description, "
                + "priority, state_id, reporter_id, assignee_id, component_id, sprint_id, story_points, created_at, updated_at, "
                + "resolved_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setLong(1, issue.getProjectId());
            ps.setString(2, issue.getKey());
            bindFields(ps, 3, issue);
            ps.executeUpdate();
        }
        Issue saved = issue.copy();
        saved.setId(Jdbc.lastInsertId(c));
        writeLabels(c, saved);
        return saved;
    }

    @Override
    public void update(Connection c, Issue issue) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("UPDATE issues SET type = ?, title = ?, description = ?, priority = ?, "
                + "state_id = ?, reporter_id = ?, assignee_id = ?, component_id = ?, sprint_id = ?, story_points = ?, "
                + "created_at = ?, updated_at = ?, resolved_at = ? WHERE id = ?")) {
            bindFields(ps, 1, issue);
            ps.setLong(14, issue.getId());
            ps.executeUpdate();
        }
        writeLabels(c, issue);
    }

    @Override
    public void delete(Connection c, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM issues WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
    }

    @Override
    public Optional<Issue> findById(Connection c, long id) throws SQLException {
        List<Issue> found = query(c, SELECT + " WHERE id = ?", id);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Override
    public List<Issue> findByIds(Connection c, List<Long> ids) throws SQLException {
        if (ids.isEmpty()) {
            return List.of();
        }
        String marks = String.join(", ", Collections.nCopies(ids.size(), "?"));
        Map<Long, Issue> byId = new HashMap<>();
        for (Issue i : query(c, SELECT + " WHERE id IN (" + marks + ")", ids.toArray())) {
            byId.put(i.getId(), i);
        }
        List<Issue> result = new ArrayList<>();
        for (Long id : ids) {
            Issue i = byId.get(id);
            if (i != null) {
                result.add(i);
            }
        }
        return result;
    }

    @Override
    public List<Issue> findByProject(Connection c, long projectId) throws SQLException {
        return query(c, SELECT + " WHERE project_id = ? ORDER BY id", projectId);
    }

    @Override
    public List<Issue> findBySprint(Connection c, long sprintId) throws SQLException {
        return query(c, SELECT + " WHERE sprint_id = ? ORDER BY priority DESC, id", sprintId);
    }

    @Override
    public List<Issue> findBacklog(Connection c, long projectId) throws SQLException {
        return query(c, SELECT + " WHERE project_id = ? AND sprint_id IS NULL AND resolved_at IS NULL "
                + "ORDER BY priority DESC, id", projectId);
    }

    // The 13 columns shared by insert and update, from type to resolved_at.
    private static void bindFields(PreparedStatement ps, int first, Issue i) throws SQLException {
        int n = first;
        ps.setString(n++, i.getType().name());
        ps.setString(n++, i.getTitle());
        ps.setString(n++, i.getDescription());
        ps.setInt(n++, i.getPriority().level());
        ps.setLong(n++, i.getStateId());
        ps.setLong(n++, i.getReporterId());
        Jdbc.setNullableLong(ps, n++, i.getAssigneeId());
        Jdbc.setNullableLong(ps, n++, i.getComponentId());
        Jdbc.setNullableLong(ps, n++, i.getSprintId());
        Jdbc.setNullableInt(ps, n++, i.getStoryPoints());
        Jdbc.setInstant(ps, n++, i.getCreatedAt());
        Jdbc.setInstant(ps, n++, i.getUpdatedAt());
        Jdbc.setInstant(ps, n, i.getResolvedAt());
    }

    // Labels are replaced as a whole: delete the old rows, insert the new ones.
    private static void writeLabels(Connection c, Issue issue) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM issue_labels WHERE issue_id = ?")) {
            ps.setLong(1, issue.getId());
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO issue_labels (issue_id, label) VALUES (?, ?)")) {
            for (String label : issue.getLabels()) {
                ps.setLong(1, issue.getId());
                ps.setString(2, label);
                ps.executeUpdate();
            }
        }
    }

    private static List<Issue> query(Connection c, String sql, Object... params) throws SQLException {
        List<Issue> result = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
        }
        for (Issue i : result) {
            i.setLabels(labelsOf(c, i.getId()));
        }
        return result;
    }

    private static Set<String> labelsOf(Connection c, long issueId) throws SQLException {
        Set<String> labels = new TreeSet<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT label FROM issue_labels WHERE issue_id = ?")) {
            ps.setLong(1, issueId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    labels.add(rs.getString(1));
                }
            }
        }
        return labels;
    }

    private static Issue map(ResultSet rs) throws SQLException {
        return Issue.builder()
                .id(rs.getLong("id"))
                .projectId(rs.getLong("project_id"))
                .key(rs.getString("issue_key"))
                .type(IssueType.valueOf(rs.getString("type")))
                .title(rs.getString("title"))
                .description(rs.getString("description"))
                .priority(Priority.fromLevel(rs.getInt("priority")))
                .stateId(rs.getLong("state_id"))
                .reporterId(rs.getLong("reporter_id"))
                .assigneeId(Jdbc.getNullableLong(rs, "assignee_id"))
                .componentId(Jdbc.getNullableLong(rs, "component_id"))
                .sprintId(Jdbc.getNullableLong(rs, "sprint_id"))
                .storyPoints(Jdbc.getNullableInt(rs, "story_points"))
                .createdAt(Jdbc.getInstant(rs, "created_at"))
                .updatedAt(Jdbc.getInstant(rs, "updated_at"))
                .resolvedAt(Jdbc.getInstant(rs, "resolved_at"))
                .build();
    }
}
