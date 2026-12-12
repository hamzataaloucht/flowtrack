package com.flowtrack.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Project;
import com.flowtrack.api.Role;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.User;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DashboardModelTest {

    private AppContext ctx;
    private DashboardModel dashboard;
    private User admin;
    private User hamza;
    private Project ft;
    private Project mob;

    @BeforeEach
    void setUp() {
        ctx = AppContext.inMemory(Clock.fixed(Instant.parse("2026-12-12T09:00:00Z"), ZoneOffset.UTC));
        ctx.firstStart();
        admin = ctx.users().authenticate("admin", "admin1234".toCharArray()).orElseThrow();
        hamza = ctx.users().create("hamza", "Hamza", "password1".toCharArray(), Set.of(Role.DEVELOPER), admin);
        ft = ctx.projects().create("FlowTrack", "FT", "", ctx.workflows().defaultWorkflowId(), admin);
        mob = ctx.projects().create("Mobile", "MOB", "", ctx.workflows().defaultWorkflowId(), admin);
        dashboard = new DashboardModel(ctx.projects(), ctx.issues(), ctx.sprints(), ctx.clock());
    }

    @AfterEach
    void tearDown() {
        ctx.close();
    }

    private Issue issue(Project p, String title, Priority priority, User assignee) {
        return ctx.issues().create(new NewIssueRequest(p.id(), IssueType.TASK, title, "", priority,
                assignee == null ? null : assignee.id(), 3, null, Set.of()), admin);
    }

    @Test
    void myIssues_overAllProjects_mostUrgentFirst() {
        issue(ft, "low one", Priority.LOW, hamza);
        issue(mob, "urgent one", Priority.HIGHEST, hamza);
        issue(ft, "medium one", Priority.MEDIUM, hamza);
        issue(ft, "not mine", Priority.HIGHEST, admin);
        issue(ft, "nobody's", Priority.HIGHEST, null);
        assertEquals(List.of("urgent one", "medium one", "low one"),
                dashboard.myOpenIssues(hamza).stream().map(Issue::getTitle).toList());
        assertEquals("Hello Hamza, 3 issues are assigned to you.", dashboard.greeting(hamza));
    }

    @Test
    void greeting_withOneOrNoIssue() {
        assertEquals("Hello Hamza, nothing is assigned to you.", dashboard.greeting(hamza));
        issue(ft, "one", Priority.LOW, hamza);
        assertEquals("Hello Hamza, 1 issue is assigned to you.", dashboard.greeting(hamza));
    }

    @Test
    void projectLines_countOpenAndUrgentUnassigned() {
        issue(ft, "a", Priority.HIGHEST, null);
        issue(ft, "b", Priority.HIGH, null);
        issue(ft, "c", Priority.HIGH, hamza);
        issue(ft, "d", Priority.MEDIUM, null);
        assertEquals(List.of(new DashboardModel.ProjectLine("FT", "FlowTrack", 4, 2, "no active sprint"),
                new DashboardModel.ProjectLine("MOB", "Mobile", 0, 0, "no active sprint")), dashboard.projectLines());
    }

    @Test
    void sprintText_daysLeftOrLate() {
        LocalDate today = LocalDate.of(2026, 12, 12);
        Sprint s = ctx.sprints().create(ft.id(), "Sprint 1", "", today.minusDays(5), today.plusDays(3), 10, admin);
        ctx.sprints().start(s.id(), admin);
        assertEquals("Sprint 1 · 3 days left", dashboard.sprintText(ft.id()));
        assertEquals("no active sprint", dashboard.sprintText(mob.id()));

        Sprint m = ctx.sprints().create(mob.id(), "Sprint 1", "", today.minusDays(9), today.minusDays(1), 10, admin);
        ctx.sprints().start(m.id(), admin);
        assertEquals("Sprint 1 · 1 day late", dashboard.sprintText(mob.id()));
    }

    @Test
    void sprintText_endsToday_andSeveralDaysLate() {
        LocalDate today = LocalDate.of(2026, 12, 12);
        Sprint s = ctx.sprints().create(ft.id(), "S", "", today.minusDays(5), today, 10, admin);
        ctx.sprints().start(s.id(), admin);
        assertEquals("S · ends today", dashboard.sprintText(ft.id()));
        Sprint m = ctx.sprints().create(mob.id(), "M", "", today.minusDays(9), today.minusDays(4), 10, admin);
        ctx.sprints().start(m.id(), admin);
        assertEquals("M · 4 days late", dashboard.sprintText(mob.id()));
    }
}
