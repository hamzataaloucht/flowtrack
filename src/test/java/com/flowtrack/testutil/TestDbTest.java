package com.flowtrack.testutil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.flowtrack.api.Role;
import com.flowtrack.api.SprintStatus;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class TestDbTest {

    @Test
    void freshDatabaseHasTheSchemaAndNoData() {
        try (TestDb t = TestDb.fresh()) {
            assertEquals(0, t.count("users"));
            assertEquals(1, t.count("schema_version"));
        }
    }

    @Test
    void helpersInsertConnectedRows() {
        try (TestDb t = TestDb.fresh()) {
            long amine = t.user("amine", Role.DEVELOPER, Role.REVIEWER);
            long scrum = t.workflow("Scrum", "To Do", "In Progress", "Done");
            long ft = t.project("FT", scrum, amine);
            t.sprint(ft, "Sprint 1", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 14), SprintStatus.PLANNED);
            assertEquals(2, t.count("user_roles"));
            assertEquals(3, t.stateIds(scrum).size());
            assertEquals(2, t.count("transitions"));
            assertEquals(1, t.count("projects"));
            assertEquals(1, t.count("sprints"));
        }
    }

    @Test
    void eachFreshDatabaseIsEmpty() {
        try (TestDb a = TestDb.fresh(); TestDb b = TestDb.fresh()) {
            a.user("amine", Role.ADMIN);
            assertEquals(1, a.count("users"));
            assertEquals(0, b.count("users"));
        }
    }

    @Test
    void stateIdsFollowThePositions() {
        try (TestDb t = TestDb.fresh()) {
            List<Long> ids = t.stateIds(t.workflow("Basic", "Open", "Closed"));
            assertNotEquals(ids.get(0), ids.get(1));
            assertEquals(ids.get(0) + 1, (long) ids.get(1));
        }
    }

    @Test
    void workflowNeedsTwoStates() {
        try (TestDb t = TestDb.fresh()) {
            assertThrows(IllegalArgumentException.class, () -> t.workflow("Bad", "Only"));
        }
    }
}
