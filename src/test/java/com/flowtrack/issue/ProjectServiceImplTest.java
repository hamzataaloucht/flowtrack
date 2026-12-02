package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.Project;
import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.testutil.TestDb;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProjectServiceImplTest {

    private TestDb t;
    private ProjectServiceImpl service;
    private User admin;
    private long workflow;

    @BeforeEach
    void setUp() {
        t = TestDb.fresh();
        admin = new User(t.user("admin", Role.ADMIN), "admin", "Admin", Set.of(Role.ADMIN), true);
        workflow = t.workflow("Scrum", "To Do", "Done");
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        service = new ProjectServiceImpl(t.database(), new JdbcProjectRepository(), new ProjectValidator(), clock);
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    @Test
    void adminCreatesAProjectHeLeads() {
        Project p = service.create("FlowTrack", "FT", "Our tracker", workflow, admin);
        assertEquals(admin.id(), p.leadId());
        assertEquals(p, service.findByKey("FT").orElseThrow());
        assertEquals(p, service.findById(p.id()).orElseThrow());
        assertEquals(List.of(p), service.findAll());
    }

    @Test
    void keyRulesAndDuplicates() {
        service.create("FlowTrack", "FT", "", workflow, admin);
        ValidationException dup = assertThrows(ValidationException.class, () -> service.create("Other", "FT", "", workflow, admin));
        assertEquals(List.of("Key 'FT' is already used"), dup.errors());
        ValidationException bad = assertThrows(ValidationException.class, () -> service.create("", "f", "", workflow, admin));
        assertEquals(2, bad.errors().size());
    }

    @Test
    void nonAdminIsRefused() {
        User dev = new User(t.user("amine", Role.DEVELOPER), "amine", "Amine", Set.of(Role.DEVELOPER), true);
        assertThrows(PermissionDeniedException.class, () -> service.create("FlowTrack", "FT", "", workflow, dev));
        assertEquals(0, t.count("projects"));
    }
}
