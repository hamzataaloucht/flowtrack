package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Project;
import com.flowtrack.api.Role;
import com.flowtrack.testutil.TestDb;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdbcProjectRepositoryTest {

    private TestDb t;
    private final JdbcProjectRepository repo = new JdbcProjectRepository();
    private long workflow;
    private long lead;

    @BeforeEach
    void setUp() {
        t = TestDb.fresh();
        lead = t.user("amine", Role.ADMIN);
        workflow = t.workflow("Scrum", "To Do", "Done");
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    private Project insert(String key, String name) {
        Project p = new Project(0, key, name, "", workflow, lead, Instant.parse("2026-12-01T10:00:00Z"));
        return t.database().inTransaction(c -> repo.insert(c, p));
    }

    @Test
    void insertAndFindByIdOrKey() {
        Project saved = insert("FT", "FlowTrack");
        assertTrue(saved.id() > 0);
        assertEquals(saved, t.database().withConnection(c -> repo.findById(c, saved.id())).orElseThrow());
        assertEquals(saved, t.database().withConnection(c -> repo.findByKey(c, "FT")).orElseThrow());
        assertTrue(t.database().withConnection(c -> repo.findByKey(c, "XX")).isEmpty());
    }

    @Test
    void findAllSortedByName() {
        insert("ZZ", "Zebra");
        insert("AP", "apollo");
        List<String> names = t.database().withConnection(repo::findAll).stream().map(Project::name).toList();
        assertEquals(List.of("apollo", "Zebra"), names);
    }

    @Test
    void nextIssueNumberCountsUp() {
        Project p = insert("FT", "FlowTrack");
        assertEquals(1, (int) t.database().inTransaction(c -> repo.nextIssueNumber(c, p.id())));
        assertEquals(2, (int) t.database().inTransaction(c -> repo.nextIssueNumber(c, p.id())));
        assertEquals(3, (int) t.database().inTransaction(c -> repo.nextIssueNumber(c, p.id())));
    }
}
