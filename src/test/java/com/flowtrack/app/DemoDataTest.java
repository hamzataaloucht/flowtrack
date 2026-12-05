package com.flowtrack.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Project;
import com.flowtrack.api.User;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DemoDataTest {

    private AppContext ctx;
    private DemoData demo;
    private User admin;

    @BeforeEach
    void open() {
        ctx = AppContext.inMemory(Clock.fixed(Instant.parse("2026-12-03T09:00:00Z"), ZoneOffset.UTC));
        ctx.firstStart();
        admin = ctx.users().authenticate("admin", "admin1234".toCharArray()).orElseThrow();
        demo = new DemoData(ctx.projects(), ctx.issues(), ctx.workflows());
    }

    @AfterEach
    void close() {
        ctx.close();
    }

    @Test
    void emptyDatabase_getsOneProjectWithIssues() {
        assertTrue(demo.createIfEmpty(admin));
        List<Project> all = ctx.projects().findAll();
        assertEquals(1, all.size());
        Project ft = all.get(0);
        assertEquals(DemoData.KEY, ft.key());
        assertEquals(ctx.workflows().defaultWorkflowId(), ft.workflowId());
        List<Issue> issues = ctx.issues().findByProject(ft.id());
        assertEquals(4, issues.size());
        long todo = ctx.workflowEngine().initialState(ft.workflowId()).id();
        assertTrue(issues.stream().allMatch(i -> i.getStateId() == todo));
    }

    @Test
    void secondCall_doesNothing() {
        assertTrue(demo.createIfEmpty(admin));
        assertFalse(demo.createIfEmpty(admin));
        assertEquals(1, ctx.projects().findAll().size());
        assertEquals(4, ctx.issues().findByProject(ctx.projects().findAll().get(0).id()).size());
    }
}
