package com.flowtrack.workflow;

import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.Transition;
import com.flowtrack.api.WorkflowSummary;
import com.flowtrack.db.Database;
import com.flowtrack.db.Jdbc;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// Workflows in SQLite: tables workflows, states, transitions and transition_guards.
public final class JdbcWorkflowRepository implements WorkflowRepository {

    private final Database db;

    public JdbcWorkflowRepository(Database db) {
        this.db = db;
    }

    @Override
    public Optional<Workflow> findById(long workflowId) {
        return db.withConnection(c -> load(c, workflowId));
    }

    @Override
    public Optional<Workflow> findByStateId(long stateId) {
        return db.withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT workflow_id FROM states WHERE id = ?")) {
                ps.setLong(1, stateId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? load(c, rs.getLong(1)) : Optional.<Workflow>empty();
                }
            }
        });
    }

    @Override
    public List<WorkflowSummary> findAll() {
        return db.withConnection(c -> {
            List<WorkflowSummary> result = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement("SELECT id, name, is_default FROM workflows ORDER BY name");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new WorkflowSummary(rs.getLong("id"), rs.getString("name"), Jdbc.getBoolean(rs, "is_default")));
                }
            }
            return result;
        });
    }

    /*
     * One transaction: (1) the workflows row, (2) states updated, inserted (temporary id -> real id) or deleted,
     * (3) all transitions deleted and inserted again with the real state ids, (4) their guards with their position,
     * (5) the initial state. Then the workflow is read back from the database.
     */
    @Override
    public Workflow save(Workflow w) {
        long id = db.inTransaction(c -> {
            long workflowId = saveRow(c, w);
            Map<Long, Long> stateIds = saveStates(c, workflowId, w);
            run(c, "DELETE FROM transitions WHERE workflow_id = ?", workflowId);
            for (Transition t : w.transitions()) {
                long tid = insertTransition(c, workflowId, stateIds.get(t.fromStateId()), stateIds.get(t.toStateId()), t.name());
                int position = 0;
                for (GuardRule g : w.guardsOf(t.id())) {
                    insertGuard(c, tid, g, position++);
                }
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE workflows SET initial_state_id = ? WHERE id = ?")) {
                Jdbc.setNullableLong(ps, 1, stateIds.get(w.getInitialStateId()));
                ps.setLong(2, workflowId);
                ps.executeUpdate();
            }
            return workflowId;
        });
        return findById(id).orElseThrow();
    }

    @Override
    public void delete(long workflowId) {
        db.inTransaction(c -> {
            run(c, "UPDATE workflows SET initial_state_id = NULL WHERE id = ?", workflowId);
            return run(c, "DELETE FROM workflows WHERE id = ?", workflowId);
        });
    }

    @Override
    public int countIssuesInState(long stateId) {
        return db.withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM issues WHERE state_id = ?")) {
                ps.setLong(1, stateId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getInt(1);
                }
            }
        });
    }

    private static long saveRow(Connection c, Workflow w) throws SQLException {
        if (w.getId() > 0) {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE workflows SET name = ?, description = ?, is_default = ?, initial_state_id = NULL WHERE id = ?")) {
                ps.setString(1, w.getName());
                ps.setString(2, w.getDescription());
                Jdbc.setBoolean(ps, 3, w.isDefault());
                ps.setLong(4, w.getId());
                ps.executeUpdate();
            }
            return w.getId();
        }
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO workflows (name, description, is_default) VALUES (?, ?, ?)")) {
            ps.setString(1, w.getName());
            ps.setString(2, w.getDescription());
            Jdbc.setBoolean(ps, 3, w.isDefault());
            ps.executeUpdate();
        }
        return Jdbc.lastInsertId(c);
    }

    // Returns the map "id in the Workflow object -> id in the database".
    private static Map<Long, Long> saveStates(Connection c, long workflowId, Workflow w) throws SQLException {
        Set<Long> existing = new HashSet<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM states WHERE workflow_id = ?")) {
            ps.setLong(1, workflowId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    existing.add(rs.getLong(1));
                }
            }
        }
        Map<Long, Long> ids = new HashMap<>();
        Set<Long> kept = new HashSet<>();
        for (State s : w.states()) {
            if (existing.contains(s.id())) {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE states SET name = ?, category = ?, position = ?, x = ?, y = ? WHERE id = ?")) {
                    bindState(ps, s);
                    ps.setLong(6, s.id());
                    ps.executeUpdate();
                }
                ids.put(s.id(), s.id());
                kept.add(s.id());
            } else {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO states (name, category, position, x, y, workflow_id) VALUES (?, ?, ?, ?, ?, ?)")) {
                    bindState(ps, s);
                    ps.setLong(6, workflowId);
                    ps.executeUpdate();
                }
                ids.put(s.id(), Jdbc.lastInsertId(c));
            }
        }
        for (long old : existing) {
            if (!kept.contains(old)) {
                run(c, "DELETE FROM states WHERE id = ?", old);
            }
        }
        return ids;
    }

    private static void bindState(PreparedStatement ps, State s) throws SQLException {
        ps.setString(1, s.name());
        ps.setString(2, s.category().name());
        ps.setInt(3, s.position());
        ps.setDouble(4, s.x());
        ps.setDouble(5, s.y());
    }

    private static long insertTransition(Connection c, long workflowId, long from, long to, String name) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO transitions (workflow_id, from_state_id, to_state_id, name) VALUES (?, ?, ?, ?)")) {
            ps.setLong(1, workflowId);
            ps.setLong(2, from);
            ps.setLong(3, to);
            ps.setString(4, name);
            ps.executeUpdate();
        }
        return Jdbc.lastInsertId(c);
    }

    private static void insertGuard(Connection c, long transitionId, GuardRule g, int position) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO transition_guards (transition_id, guard_type, parameter, position) VALUES (?, ?, ?, ?)")) {
            ps.setLong(1, transitionId);
            ps.setString(2, g.type().name());
            ps.setString(3, g.parameter());
            ps.setInt(4, position);
            ps.executeUpdate();
        }
    }

    private static Optional<Workflow> load(Connection c, long workflowId) throws SQLException {
        Workflow w;
        long initial;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT name, description, is_default, initial_state_id FROM workflows WHERE id = ?")) {
            ps.setLong(1, workflowId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                w = new Workflow(workflowId, rs.getString("name"), rs.getString("description"), Jdbc.getBoolean(rs, "is_default"));
                Long init = Jdbc.getNullableLong(rs, "initial_state_id");
                initial = init == null ? 0 : init;
            }
        }
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, name, category, position, x, y FROM states WHERE workflow_id = ? ORDER BY position, id")) {
            ps.setLong(1, workflowId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    w.addState(new State(rs.getLong("id"), workflowId, rs.getString("name"),
                            StateCategory.valueOf(rs.getString("category")), rs.getInt("position"), rs.getDouble("x"), rs.getDouble("y")));
                }
            }
        }
        w.setInitialStateId(initial);
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, from_state_id, to_state_id, name FROM transitions WHERE workflow_id = ? ORDER BY id")) {
            ps.setLong(1, workflowId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    w.addTransition(new Transition(rs.getLong("id"), workflowId, rs.getLong("from_state_id"),
                            rs.getLong("to_state_id"), rs.getString("name")));
                }
            }
        }
        for (Transition t : w.transitions()) {
            List<GuardRule> guards = new ArrayList<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT guard_type, parameter FROM transition_guards WHERE transition_id = ? ORDER BY position, id")) {
                ps.setLong(1, t.id());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        guards.add(GuardRuleFactory.create(rs.getString("guard_type"), rs.getString("parameter")));
                    }
                }
            }
            w.setGuards(t.id(), guards);
        }
        return Optional.of(w);
    }

    private static int run(Connection c, String sql, long id) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate();
        }
    }
}
