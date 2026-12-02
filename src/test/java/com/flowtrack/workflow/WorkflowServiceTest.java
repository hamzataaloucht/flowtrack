package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.Role;
import com.flowtrack.api.Transition;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.testutil.InMemoryWorkflowRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WorkflowServiceTest {

    private final User admin = new User(1, "admin", "Admin", Set.of(Role.ADMIN), true);
    private final User dev = new User(3, "amine", "Amine", Set.of(Role.DEVELOPER), true);
    private final Map<Long, Integer> projects = new HashMap<>();
    private InMemoryWorkflowRepository repo;
    private WorkflowService service;

    @BeforeEach
    void setUp() {
        repo = new InMemoryWorkflowRepository();
        service = new WorkflowService(repo, new WorkflowValidator(), id -> projects.getOrDefault(id, 0));
    }

    @Test
    void installDefaultsOnceAndScrumIsTheDefault() {
        assertEquals(2, service.installDefaults());
        assertEquals(0, service.installDefaults());
        assertEquals(List.of("Bug tracking", "Scrum"), service.all().stream().map(w -> w.name()).toList());
        assertEquals("Scrum", service.get(service.defaultWorkflowId()).getName());
    }

    @Test
    void saveValidatesAndNeedsManageWorkflows() {
        service.installDefaults();
        Workflow w = service.get(service.defaultWorkflowId());
        w.setName("");
        assertEquals(List.of("Workflow name is required"), assertThrows(ValidationException.class, () -> service.save(w, admin)).errors());
        w.setName("Scrum v2");
        assertThrows(PermissionDeniedException.class, () -> service.save(w, dev));
        assertEquals("Scrum v2", service.save(w, admin).getName());
    }

    @Test
    void stateWithIssuesCannotBeRemoved() {
        service.installDefaults();
        Workflow w = service.get(service.defaultWorkflowId());
        long review = w.stateNamed("In Review").orElseThrow().id();
        repo.setIssueCount(review, 3);
        w.removeState(review);
        long progress = w.stateNamed("In Progress").orElseThrow().id();
        long done = w.stateNamed("Done").orElseThrow().id();
        w.addTransition(new Transition(-1, w.getId(), progress, done, "Finish"));
        assertEquals(List.of("State 'In Review' still has 3 issues"),
                assertThrows(ValidationException.class, () -> service.save(w, admin)).errors());
    }

    @Test
    void copyGetsNewIdsAndIsNotBuiltIn() {
        service.installDefaults();
        Workflow scrum = service.get(service.defaultWorkflowId());
        Workflow copy = service.copy(scrum.getId(), "Team Scrum", admin);
        assertNotEquals(scrum.getId(), copy.getId());
        assertFalse(copy.isDefault());
        assertEquals(scrum.states().size(), copy.states().size());
        assertTrue(copy.states().stream().noneMatch(s -> scrum.state(s.id()).isPresent()));
        assertEquals(scrum.transitions().size(), copy.transitions().size());
    }

    @Test
    void deleteRules() {
        service.installDefaults();
        Workflow copy = service.copy(service.defaultWorkflowId(), "Mine", admin);
        assertThrows(ValidationException.class, () -> service.delete(service.defaultWorkflowId(), admin));
        projects.put(copy.getId(), 2);
        assertEquals("'Mine' is used by 2 projects",
                assertThrows(ValidationException.class, () -> service.delete(copy.getId(), admin)).getMessage());
        projects.clear();
        service.delete(copy.getId(), admin);
        assertEquals(2, service.all().size());
    }
}
