package com.flowtrack.sprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Role;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.testutil.TestDb;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdbcSprintRepositoryTest {

    private TestDb t;
    private final JdbcSprintRepository repo = new JdbcSprintRepository();
    private long project;

    @BeforeEach
    void setUp() {
        t = TestDb.fresh();
        long lead = t.user("yahya", Role.ADMIN);
        project = t.project("FT", t.workflow("Scrum", "To Do", "Done"), lead);
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    private Sprint insert(String name, int startDay) {
        LocalDate start = LocalDate.of(2026, 12, startDay);
        Sprint s = new Sprint(0, project, name, "Ship it", start, start.plusDays(9), 30, null, SprintStatus.PLANNED);
        return t.database().inTransaction(c -> repo.insert(c, s));
    }

    @Test
    void insertAndReadBack() {
        Sprint saved = insert("Sprint 1", 1);
        assertTrue(saved.id() > 0);
        Sprint read = t.database().withConnection(c -> repo.findById(c, saved.id())).orElseThrow();
        assertEquals(saved, read);
        assertNull(read.committedPoints());
    }

    @Test
    void findByProjectNewestFirst() {
        insert("Sprint 1", 1);
        insert("Sprint 2", 15);
        List<String> names = t.database().withConnection(c -> repo.findByProject(c, project)).stream().map(Sprint::name).toList();
        assertEquals(List.of("Sprint 2", "Sprint 1"), names);
    }

    @Test
    void updateStatusSetsStartedAtOnce() {
        Sprint s = insert("Sprint 1", 1);
        Sprint active = new Sprint(s.id(), project, s.name(), s.goal(), s.startDate(), s.endDate(), 30, 21, SprintStatus.ACTIVE);
        Instant now = Instant.parse("2026-12-01T09:00:00Z");
        t.database().inTransaction(c -> {
            repo.update(c, active, now);
            repo.update(c, active, now.plusSeconds(3600));
            return null;
        });
        assertEquals(Integer.valueOf(21), t.database().withConnection(c -> repo.findById(c, s.id())).orElseThrow().committedPoints());
        String startedAt = t.database().withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT started_at FROM sprints WHERE id = ?")) {
                ps.setLong(1, s.id());
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getString(1);
                }
            }
        });
        assertEquals("2026-12-01T09:00:00Z", startedAt);
    }
}
