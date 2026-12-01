package com.flowtrack.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.FlowTrackException;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class V001SchemaTest {

    private Database db;

    @BeforeEach
    void migrate() {
        db = Database.inMemory();
        assertEquals(1, new MigrationRunner(db).migrate());
    }

    @AfterEach
    void close() {
        db.close();
    }

    private List<String> columnsOf(String table) {
        return db.withConnection(c -> {
            List<String> columns = new ArrayList<>();
            try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("PRAGMA table_info(" + table + ")")) {
                while (rs.next()) {
                    columns.add(rs.getString("name"));
                }
            }
            return columns;
        });
    }

    private void run(String... statements) {
        db.inTransaction(c -> {
            try (Statement s = c.createStatement()) {
                for (String sql : statements) {
                    s.executeUpdate(sql);
                }
            }
            return null;
        });
    }

    @ParameterizedTest
    @CsvSource(delimiterString = "|", value = {
        "schema_version|version description checksum applied_at",
        "users|id username display_name password_hash active created_at",
        "user_roles|user_id role",
        "workflows|id name description initial_state_id is_default",
        "states|id workflow_id name category position x y",
        "transitions|id workflow_id from_state_id to_state_id name",
        "transition_guards|id transition_id guard_type parameter position",
        "reviews|id issue_id reviewer_id decision comment created_at",
        "projects|id project_key name description workflow_id lead_id next_issue_number created_at",
        "components|id project_id name",
        "issues|id project_id issue_key type title description priority state_id reporter_id assignee_id "
            + "component_id sprint_id story_points created_at updated_at resolved_at",
        "issue_labels|issue_id label",
        "comments|id issue_id author_id body created_at edited_at",
        "attachments|id issue_id file_name stored_path size_bytes uploaded_by uploaded_at",
        "issue_history|id issue_id user_id field old_value new_value changed_at",
        "saved_filters|id owner_id project_id name query_text shared created_at",
        "sprints|id project_id name goal start_date end_date capacity_points committed_points status started_at closed_at"
    })
    void everyTableHasItsColumns(String table, String columns) {
        assertEquals(List.of(columns.split(" ")), columnsOf(table), table);
    }

    private void insertProject() {
        run("INSERT INTO users (id, username, display_name, password_hash, created_at) VALUES (1, 'admin', 'Admin', 'x', '2026-11-30T10:00:00Z')",
            "INSERT INTO workflows (id, name) VALUES (1, 'Scrum')",
            "INSERT INTO states (id, workflow_id, name, category) VALUES (1, 1, 'To Do', 'TODO')",
            "INSERT INTO projects (id, project_key, name, workflow_id, lead_id, created_at) VALUES (1, 'FT', 'FlowTrack', 1, 1, '2026-11-30T10:00:00Z')");
    }

    private String sprint(int id, String status) {
        return "INSERT INTO sprints (id, project_id, name, start_date, end_date, status) VALUES ("
                + id + ", 1, 'Sprint " + id + "', '2026-12-01', '2026-12-10', '" + status + "')";
    }

    @Test
    void secondActiveSprintInAProjectIsRefused() {
        insertProject();
        run(sprint(1, "ACTIVE"), sprint(2, "PLANNED"));
        assertThrows(FlowTrackException.class, () -> run("UPDATE sprints SET status = 'ACTIVE' WHERE id = 2"));
        run("UPDATE sprints SET status = 'CLOSED' WHERE id = 1", "UPDATE sprints SET status = 'ACTIVE' WHERE id = 2");
    }

    @Test
    void checksRefuseBadValues() {
        insertProject();
        String issue = "INSERT INTO issues (project_id, issue_key, type, title, priority, state_id, reporter_id, created_at, updated_at) "
                + "VALUES (1, 'FT-1', '%s', 't', %d, 1, 1, 'x', 'x')";
        assertThrows(FlowTrackException.class, () -> run(String.format(issue, "EPIC", 3)));
        assertThrows(FlowTrackException.class, () -> run(String.format(issue, "BUG", 6)));
        run(String.format(issue, "BUG", 5));
        assertThrows(FlowTrackException.class, () -> run("INSERT INTO issue_labels VALUES (1, 'UI')"));
        assertThrows(FlowTrackException.class, () -> run("INSERT INTO issue_history (issue_id, user_id, field, changed_at) VALUES (1, 1, 'colour', 'x')"));
    }

    @Test
    void usernamesAreUniqueIgnoringCase() {
        insertProject();
        assertThrows(FlowTrackException.class, () -> run(
                "INSERT INTO users (username, display_name, password_hash, created_at) VALUES ('ADMIN', 'Other', 'x', 'x')"));
    }

    @Test
    void deletingAnIssueDeletesItsLabelsAndHistory() {
        insertProject();
        run("INSERT INTO issues (id, project_id, issue_key, type, title, state_id, reporter_id, created_at, updated_at) "
                + "VALUES (1, 1, 'FT-1', 'BUG', 't', 1, 1, 'x', 'x')",
            "INSERT INTO issue_labels VALUES (1, 'ui')",
            "INSERT INTO issue_history (issue_id, user_id, field, changed_at) VALUES (1, 1, 'created', 'x')",
            "DELETE FROM issues WHERE id = 1");
        int left = db.withConnection(c -> {
            try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery(
                    "SELECT (SELECT COUNT(*) FROM issue_labels) + (SELECT COUNT(*) FROM issue_history)")) {
                rs.next();
                return rs.getInt(1);
            }
        });
        assertEquals(0, left);
    }

    @Test
    void migratingTwiceIsHarmless() {
        assertEquals(0, new MigrationRunner(db).migrate());
        assertTrue(new MigrationRunner(db).currentVersion() == 1);
    }
}
