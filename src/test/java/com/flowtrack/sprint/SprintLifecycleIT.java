package com.flowtrack.sprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Project;
import com.flowtrack.api.Role;
import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.api.User;
import com.flowtrack.app.AppContext;
import com.flowtrack.report.BurndownReport;
import com.flowtrack.report.LeadTimeReport;
import com.flowtrack.report.SprintProgressReport;
import com.flowtrack.report.VelocityReport;
import com.flowtrack.user.AppSession;
import com.flowtrack.workflow.ReviewDecision;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/*
 * Acceptance scenario of a whole sprint, on the real services: planning, start,
 * work done over several days, the burndown, closing, and the reports afterwards.
 */
class SprintLifecycleIT {

    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);

    // A clock the scenario moves forward day by day.
    private static final class Calendar extends Clock {
        Instant now = Instant.parse("2026-12-01T09:00:00Z");

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }

        void day(int dayOfDecember, int hour) {
            now = Instant.parse(String.format("2026-12-%02dT%02d:00:00Z", dayOfDecember, hour));
        }
    }

    private final Calendar clock = new Calendar();
    private AppContext ctx;
    private User yahya;
    private User houssam;
    private Project ft;

    @BeforeEach
    void setUp() {
        ctx = AppContext.inMemory(clock);
        ctx.firstStart();
        User admin = ctx.users().authenticate("admin", "admin1234".toCharArray()).orElseThrow();
        yahya = ctx.users().create("yahya", "Yahya", "password1".toCharArray(), Set.of(Role.DEVELOPER), admin);
        houssam = ctx.users().create("houssam", "Houssam", "password2".toCharArray(), Set.of(Role.REVIEWER), admin);
        ft = ctx.projects().create("FlowTrack", "FT", "", ctx.workflows().defaultWorkflowId(), admin);
    }

    @AfterEach
    void tearDown() {
        ctx.close();
    }

    private Issue story(String title, int points) {
        return ctx.issues().create(new NewIssueRequest(ft.id(), IssueType.STORY, title, "", Priority.MEDIUM,
                yahya.id(), points, null, Set.of()), yahya);
    }

    private long state(String name) {
        return ctx.workflowEngine().states(ft.workflowId()).stream().filter(s -> s.name().equals(name))
                .findFirst().orElseThrow().id();
    }

    // Yahya does the work, Houssam reviews and closes it.
    private void finish(Issue i) {
        ctx.issues().moveTo(i.getId(), state("In Progress"), yahya);
        ctx.issues().moveTo(i.getId(), state("In Review"), yahya);
        ctx.reviews().submit(i.getId(), ReviewDecision.APPROVED, "", houssam);
        ctx.issues().moveTo(i.getId(), state("Done"), houssam);
    }

    @Test
    void aWholeSprint() {
        AppSession session = new AppSession();
        session.login(yahya);
        SprintPlanningModel planning = new SprintPlanningModel(ctx.sprints(), ctx.issues(), session);

        Issue login = story("Login screen", 5);
        Issue board = story("Kanban board", 8);
        Issue search = story("Search bar", 3);
        Issue later = story("Dark theme", 2);

        // planning on Dec 1
        assertEquals("Sprint 1", planning.suggestName(ft.id()));
        assertEquals(Optional.empty(), planning.create(ft.id(), "Sprint 1", "First usable version", DEC_1,
                DEC_1.plusDays(4), "15"));
        Sprint sprint = planning.openSprints(ft.id()).get(0);
        for (Issue i : List.of(login, board, search)) {
            assertEquals(Optional.empty(), planning.add(sprint.id(), i.getId()));
        }
        assertEquals("16 / 15 pts", planning.capacityText(sprint));
        assertTrue(planning.overCapacity(sprint));
        assertEquals(Optional.empty(), planning.remove(search.getId()));
        assertEquals("13 / 15 pts", planning.capacityText(sprint));
        assertEquals(List.of(search.getId(), later.getId()), planning.backlog(ft.id()).stream().map(Issue::getId).sorted().toList());
        assertEquals(Optional.empty(), planning.start(sprint.id()));
        assertEquals(SprintStatus.ACTIVE, ctx.sprints().activeSprint(ft.id()).orElseThrow().status());
        assertEquals(13, ctx.sprints().findById(sprint.id()).orElseThrow().committedPoints());

        // the login screen is done on Dec 2, the board is not finished
        clock.day(2, 16);
        finish(login);
        clock.day(3, 10);
        ctx.issues().moveTo(board.getId(), state("In Progress"), yahya);

        List<BurndownReport.Point> burndown = new BurndownReport(ctx.sprints(), ctx.issues(), clock).forSprint(sprint.id());
        assertEquals(List.of(13, 8, 8), burndown.stream().limit(3).map(BurndownReport.Point::remaining).toList());
        assertNull(burndown.get(3).remaining());
        assertEquals(13.0, burndown.get(0).ideal());
        assertEquals(0.0, burndown.get(4).ideal());

        SprintProgressReport.Row progress = ctx.progressReport().generate(ft.id()).get(0);
        assertEquals(38, progress.percentDone());
        assertEquals(1, progress.openIssues());

        // closing on Dec 5: the unfinished board goes back to the backlog
        clock.day(5, 17);
        assertEquals(Optional.empty(), planning.close(sprint.id()));
        assertNull(ctx.issues().findById(board.getId()).orElseThrow().getSprintId());
        assertEquals(3, planning.backlog(ft.id()).size());
        assertTrue(planning.openSprints(ft.id()).isEmpty());
        assertEquals("Sprint 2", planning.suggestName(ft.id()));

        List<VelocityReport.Row> velocity = ctx.velocityReport().generate(ft.id());
        assertEquals(List.of(new VelocityReport.Row("Sprint 1", 13, 5)), velocity);
        assertEquals(5.0, VelocityReport.averageVelocity(velocity));

        // created Dec 1 09:00, done Dec 2 16:00 -> 1.3 days
        assertEquals(List.of(new LeadTimeReport.Row(IssueType.STORY, 1, 1.3)),
                new LeadTimeReport(ctx.issues()).generate(ft.id()));
    }

    @Test
    void aReporterCannotPlan() {
        User admin = ctx.users().findByUsername("admin").orElseThrow();
        User sara = ctx.users().create("sara", "Sara", "password3".toCharArray(), Set.of(Role.REPORTER), admin);
        AppSession session = new AppSession();
        session.login(sara);
        SprintPlanningModel planning = new SprintPlanningModel(ctx.sprints(), ctx.issues(), session);
        assertTrue(planning.create(ft.id(), "Sprint 1", "", DEC_1, DEC_1.plusDays(4), "10").isPresent());
        assertTrue(planning.openSprints(ft.id()).isEmpty());
    }
}
