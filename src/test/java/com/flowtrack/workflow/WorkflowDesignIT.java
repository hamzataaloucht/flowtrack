package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.Priority;
import com.flowtrack.api.Project;
import com.flowtrack.api.Role;
import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.TransitionRefusedException;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.app.AppContext;
import com.flowtrack.workflow.designer.Commands;
import com.flowtrack.workflow.designer.WorkflowDesigner;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/*
 * Acceptance scenario of the workflow designer, on the real services:
 * the admin copies Scrum, adds a QA column with the designer, saves it, and a project
 * that uses the new workflow really follows it (the cache in front of the repository included).
 */
class WorkflowDesignIT {

    private AppContext ctx;
    private User admin;
    private User houssam;

    @BeforeEach
    void setUp() {
        ctx = AppContext.inMemory(Clock.fixed(Instant.parse("2026-12-04T09:00:00Z"), ZoneOffset.UTC));
        ctx.firstStart();
        admin = ctx.users().authenticate("admin", "admin1234".toCharArray()).orElseThrow();
        houssam = ctx.users().create("houssam", "Houssam", "password1".toCharArray(), Set.of(Role.REVIEWER), admin);
    }

    @AfterEach
    void tearDown() {
        ctx.close();
    }

    private Workflow scrumWithQa() {
        Workflow copy = ctx.workflows().copy(ctx.workflows().defaultWorkflowId(), "Scrum with QA", admin);
        WorkflowDesigner designer = new WorkflowDesigner(copy);
        Workflow w = designer.workflow();
        long review = w.stateNamed("In Review").orElseThrow().id();
        long done = w.stateNamed("Done").orElseThrow().id();
        long approve = w.transitionBetween(review, done).orElseThrow().id();

        long qa = designer.newTempId();
        designer.run(Commands.addState(qa, "QA", StateCategory.IN_PROGRESS, 760, 120));
        designer.run(Commands.removeTransition(approve));
        designer.run(Commands.addTransition(designer.newTempId(), review, qa, "Send to QA"));
        long pass = designer.newTempId();
        designer.run(Commands.addTransition(pass, qa, done, "Pass"));
        designer.run(Commands.setGuards(pass, List.of(new RequiredRoleGuard(Role.REVIEWER))));
        designer.run(Commands.moveState(done, 940, 120));
        assertTrue(designer.isDirty());

        Workflow saved = ctx.workflows().save(designer.workflow(), admin);
        designer.saved(saved);
        assertFalse(designer.isDirty());
        return saved;
    }

    @Test
    void aProjectFollowsTheNewWorkflow() {
        Workflow w = scrumWithQa();
        assertEquals(List.of("To Do", "In Progress", "In Review", "Done", "QA"),
                w.states().stream().map(State::name).toList());
        assertEquals(3, ctx.workflows().all().size());

        Project p = ctx.projects().create("Mobile", "MOB", "", w.getId(), admin);
        Issue i = ctx.issues().create(new NewIssueRequest(p.id(), IssueType.STORY, "Offline mode", "", Priority.HIGH,
                admin.id(), 5, null, Set.of()), admin);
        long progress = w.stateNamed("In Progress").orElseThrow().id();
        long review = w.stateNamed("In Review").orElseThrow().id();
        long qa = w.stateNamed("QA").orElseThrow().id();
        long done = w.stateNamed("Done").orElseThrow().id();

        ctx.issues().moveTo(i.getId(), progress, admin);
        ctx.issues().moveTo(i.getId(), review, admin);
        // the old shortcut In Review -> Done does not exist any more
        TransitionRefusedException noShortcut = assertThrows(TransitionRefusedException.class,
                () -> ctx.issues().moveTo(i.getId(), done, admin));
        assertFalse(noShortcut.reasons().isEmpty());

        ctx.issues().moveTo(i.getId(), qa, admin);
        assertEquals(List.of("Pass"), ctx.workflowEngine().availableTransitions(
                ctx.issues().findById(i.getId()).orElseThrow(), houssam).stream()
                .filter(t -> t.toStateId() == done).map(com.flowtrack.api.Transition::name).toList());
        ctx.issues().moveTo(i.getId(), done, houssam);
        assertTrue(ctx.issues().findById(i.getId()).orElseThrow().isResolved());

        String uml = WorkflowPlantUml.of(ctx.workflows().get(w.getId()));
        assertTrue(uml.contains(" : Pass\\n[Only a Reviewer]"));
    }

    @Test
    void aStateWithIssuesCannotBeDeleted() {
        Workflow w = scrumWithQa();
        Project p = ctx.projects().create("Mobile", "MOB", "", w.getId(), admin);
        ctx.issues().create(new NewIssueRequest(p.id(), IssueType.TASK, "Icons", "", Priority.LOW, null, null, null,
                Set.of()), admin);

        WorkflowDesigner designer = new WorkflowDesigner(ctx.workflows().get(w.getId()));
        long todo = designer.workflow().stateNamed("To Do").orElseThrow().id();
        long progress = designer.workflow().stateNamed("In Progress").orElseThrow().id();
        designer.run(Commands.setInitialState(progress));
        designer.run(Commands.removeState(todo));
        ValidationException e = assertThrows(ValidationException.class,
                () -> ctx.workflows().save(designer.workflow(), admin));
        assertTrue(e.errors().contains("State 'To Do' still has 1 issue"));

        designer.undo();
        designer.undo();
        assertEquals(5, designer.workflow().states().size());
        assertFalse(designer.isDirty());
    }

    @Test
    void onlyAnAdminDesignsWorkflows() {
        assertThrows(PermissionDeniedException.class,
                () -> ctx.workflows().copy(ctx.workflows().defaultWorkflowId(), "Mine", houssam));
    }
}
