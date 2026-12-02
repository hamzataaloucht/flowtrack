package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Role;
import com.flowtrack.api.State;
import com.flowtrack.api.StateCategory;
import com.flowtrack.api.Transition;
import com.flowtrack.testutil.TestDb;
import java.sql.PreparedStatement;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdbcWorkflowRepositoryTest {

    private TestDb t;
    private JdbcWorkflowRepository repo;

    @BeforeEach
    void setUp() {
        t = TestDb.fresh();
        repo = new JdbcWorkflowRepository(t.database());
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    @Test
    void saveNewGivesRealIdsAndFindByIdReadsTheSameWorkflow() {
        Workflow saved = repo.save(DefaultWorkflows.scrum());
        assertTrue(saved.getId() > 0);
        assertTrue(saved.states().stream().allMatch(s -> s.id() > 0));
        assertEquals(List.of("To Do", "In Progress", "In Review", "Done"), saved.states().stream().map(State::name).toList());
        assertEquals("To Do", saved.initialState().orElseThrow().name());
        assertEquals(6, saved.transitions().size());
        long review = saved.stateNamed("In Review").orElseThrow().id();
        long done = saved.stateNamed("Done").orElseThrow().id();
        List<GuardRule> guards = saved.guardsOf(saved.transitionBetween(review, done).orElseThrow().id());
        assertEquals(List.of(new RequiredRoleGuard(Role.REVIEWER), new ApprovedReviewGuard(1)), guards);
        assertEquals(4, t.count("states"));
        assertEquals(5, t.count("transition_guards"));
    }

    @Test
    void updateRenamesAddsAndRemovesStates() {
        Workflow w = repo.save(DefaultWorkflows.scrum());
        long review = w.stateNamed("In Review").orElseThrow().id();
        w.setName("My Scrum");
        w.setDefault(false);
        w.removeState(review);
        w.addState(new State(-1, w.getId(), "QA", StateCategory.IN_PROGRESS, 4));
        long progress = w.stateNamed("In Progress").orElseThrow().id();
        long done = w.stateNamed("Done").orElseThrow().id();
        w.addTransition(new Transition(-1, w.getId(), progress, -1, "Test"));
        w.addTransition(new Transition(-2, w.getId(), -1, done, "Pass"));
        Workflow saved = repo.save(w);
        assertEquals("My Scrum", saved.getName());
        assertEquals(List.of("To Do", "In Progress", "Done", "QA"), saved.states().stream().map(State::name).toList());
        long qa = saved.stateNamed("QA").orElseThrow().id();
        assertTrue(saved.transitionBetween(progress, qa).isPresent());
        assertTrue(saved.transitionBetween(qa, done).isPresent());
        assertEquals(4, t.count("states"));
    }

    @Test
    void findByStateIdAndFindAll() {
        Workflow scrum = repo.save(DefaultWorkflows.scrum());
        repo.save(DefaultWorkflows.bugTracking());
        assertEquals(scrum.getId(), repo.findByStateId(scrum.getInitialStateId()).orElseThrow().getId());
        assertTrue(repo.findByStateId(999).isEmpty());
        assertEquals(List.of("Bug tracking", "Scrum"), repo.findAll().stream().map(s -> s.name()).toList());
    }

    @Test
    void deleteCascadesToStatesTransitionsAndGuards() {
        Workflow scrum = repo.save(DefaultWorkflows.scrum());
        repo.delete(scrum.getId());
        assertTrue(repo.findById(scrum.getId()).isEmpty());
        assertEquals(0, t.count("states") + t.count("transitions") + t.count("transition_guards"));
    }

    @Test
    void countIssuesInState() {
        Workflow scrum = repo.save(DefaultWorkflows.scrum());
        long lead = t.user("amine", Role.ADMIN);
        long project = t.project("FT", scrum.getId(), lead);
        t.database().inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO issues (project_id, issue_key, type, title, state_id, "
                    + "reporter_id, created_at, updated_at) VALUES (?, 'FT-1', 'BUG', 't', ?, ?, 'x', 'x')")) {
                ps.setLong(1, project);
                ps.setLong(2, scrum.getInitialStateId());
                ps.setLong(3, lead);
                return ps.executeUpdate();
            }
        });
        assertEquals(1, repo.countIssuesInState(scrum.getInitialStateId()));
        assertEquals(0, repo.countIssuesInState(scrum.stateNamed("Done").orElseThrow().id()));
    }
}
