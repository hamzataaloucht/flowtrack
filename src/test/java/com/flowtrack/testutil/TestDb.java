package com.flowtrack.testutil;

import com.flowtrack.api.Role;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.api.StateCategory;
import com.flowtrack.db.Database;
import com.flowtrack.db.Jdbc;
import com.flowtrack.db.MigrationRunner;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/*
 * A real database with the full schema, in memory, for integration tests (*IT and repository tests).
 * The helpers insert the rows a test usually needs in one line:
 *
 *   try (TestDb t = TestDb.fresh()) {
 *       long amine = t.user("amine", Role.DEVELOPER);
 *       long scrum = t.workflow("Scrum", "To Do", "In Progress", "Done");
 *       long ft = t.project("FT", scrum, amine);
 *   }
 */
public final class TestDb implements AutoCloseable {

    private static final String NOW = "2026-11-30T09:00:00Z";

    private final Database database;

    private TestDb(Database database) {
        this.database = database;
    }

    public static TestDb fresh() {
        Database db = Database.inMemory();
        new MigrationRunner(db).migrate();
        return new TestDb(db);
    }

    public Database database() {
        return database;
    }

    // A user whose password hash is a placeholder (login is tested with the real hasher).
    public long user(String username, Role... roles) {
        return database.inTransaction(c -> {
            long id;
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO users (username, display_name, password_hash, active, created_at) VALUES (?, ?, 'test', 1, ?)")) {
                ps.setString(1, username);
                ps.setString(2, Character.toUpperCase(username.charAt(0)) + username.substring(1));
                ps.setString(3, NOW);
                ps.executeUpdate();
                id = Jdbc.lastInsertId(c);
            }
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO user_roles (user_id, role) VALUES (?, ?)")) {
                for (Role role : roles) {
                    ps.setLong(1, id);
                    ps.setString(2, role.name());
                    ps.executeUpdate();
                }
            }
            return id;
        });
    }

    // A workflow with the given states in order: the first is the initial state, the last is DONE,
    // the others are IN_PROGRESS. Each state has a transition to the next one.
    public long workflow(String name, String... stateNames) {
        if (stateNames.length < 2) {
            throw new IllegalArgumentException("A workflow needs at least 2 states");
        }
        return database.inTransaction(c -> {
            long workflowId;
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO workflows (name) VALUES (?)")) {
                ps.setString(1, name);
                ps.executeUpdate();
                workflowId = Jdbc.lastInsertId(c);
            }
            List<Long> ids = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO states (workflow_id, name, category, position) VALUES (?, ?, ?, ?)")) {
                for (int i = 0; i < stateNames.length; i++) {
                    StateCategory category = i == 0 ? StateCategory.TODO
                            : i == stateNames.length - 1 ? StateCategory.DONE : StateCategory.IN_PROGRESS;
                    ps.setLong(1, workflowId);
                    ps.setString(2, stateNames[i]);
                    ps.setString(3, category.name());
                    ps.setInt(4, i);
                    ps.executeUpdate();
                    ids.add(Jdbc.lastInsertId(c));
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO transitions (workflow_id, from_state_id, to_state_id, name) VALUES (?, ?, ?, ?)")) {
                for (int i = 0; i + 1 < ids.size(); i++) {
                    ps.setLong(1, workflowId);
                    ps.setLong(2, ids.get(i));
                    ps.setLong(3, ids.get(i + 1));
                    ps.setString(4, "To " + stateNames[i + 1]);
                    ps.executeUpdate();
                }
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE workflows SET initial_state_id = ? WHERE id = ?")) {
                ps.setLong(1, ids.get(0));
                ps.setLong(2, workflowId);
                ps.executeUpdate();
            }
            return workflowId;
        });
    }

    // Ids of the workflow's states, ordered by position.
    public List<Long> stateIds(long workflowId) {
        return database.withConnection(c -> {
            List<Long> ids = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM states WHERE workflow_id = ? ORDER BY position")) {
                ps.setLong(1, workflowId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ids.add(rs.getLong(1));
                    }
                }
            }
            return ids;
        });
    }

    public long project(String key, long workflowId, long leadId) {
        return database.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO projects (project_key, name, workflow_id, lead_id, created_at) VALUES (?, ?, ?, ?, ?)")) {
                ps.setString(1, key);
                ps.setString(2, key + " project");
                ps.setLong(3, workflowId);
                ps.setLong(4, leadId);
                ps.setString(5, NOW);
                ps.executeUpdate();
            }
            return Jdbc.lastInsertId(c);
        });
    }

    public long sprint(long projectId, String name, LocalDate start, LocalDate end, SprintStatus status) {
        return database.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO sprints (project_id, name, start_date, end_date, capacity_points, status) VALUES (?, ?, ?, ?, 20, ?)")) {
                ps.setLong(1, projectId);
                ps.setString(2, name);
                Jdbc.setDate(ps, 3, start);
                Jdbc.setDate(ps, 4, end);
                ps.setString(5, status.name());
                ps.executeUpdate();
            }
            return Jdbc.lastInsertId(c);
        });
    }

    // Number of rows in a table (the table name comes from the test, never from a user).
    public int count(String table) {
        return database.withConnection(c -> {
            try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM " + table)) {
                rs.next();
                return rs.getInt(1);
            }
        });
    }

    @Override
    public void close() {
        database.close();
    }
}
