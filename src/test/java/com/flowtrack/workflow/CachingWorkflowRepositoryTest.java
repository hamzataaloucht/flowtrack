package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.WorkflowSummary;
import com.flowtrack.testutil.InMemoryWorkflowRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CachingWorkflowRepositoryTest {

    // Counts the calls that reach the "database".
    private static final class CountingRepository implements WorkflowRepository {
        final InMemoryWorkflowRepository inner = new InMemoryWorkflowRepository();
        int reads;

        public Optional<Workflow> findById(long id) { reads++; return inner.findById(id); }
        public Optional<Workflow> findByStateId(long id) { reads++; return inner.findByStateId(id); }
        public List<WorkflowSummary> findAll() { return inner.findAll(); }
        public Workflow save(Workflow w) { return inner.save(w); }
        public void delete(long id) { inner.delete(id); }
        public int countIssuesInState(long id) { return inner.countIssuesInState(id); }
    }

    private CountingRepository real;
    private CachingWorkflowRepository proxy;
    private Workflow scrum;

    @BeforeEach
    void setUp() {
        real = new CountingRepository();
        scrum = real.inner.save(DefaultWorkflows.scrum());
        proxy = new CachingWorkflowRepository(real);
    }

    @Test
    void secondReadComesFromMemory() {
        proxy.findById(scrum.getId());
        proxy.findById(scrum.getId());
        proxy.findByStateId(scrum.getInitialStateId());
        assertEquals(1, real.reads);
    }

    @Test
    void stateLookupFillsTheCacheToo() {
        proxy.findByStateId(scrum.getInitialStateId());
        proxy.findById(scrum.getId());
        assertEquals(1, real.reads);
    }

    @Test
    void saveReplacesTheCachedVersion() {
        Workflow w = proxy.findById(scrum.getId()).orElseThrow();
        w.setName("My Scrum");
        proxy.save(w);
        assertEquals("My Scrum", proxy.findById(scrum.getId()).orElseThrow().getName());
    }

    @Test
    void callersGetCopies() {
        proxy.findById(scrum.getId()).orElseThrow().setName("Changed outside");
        assertEquals("Scrum", proxy.findById(scrum.getId()).orElseThrow().getName());
    }

    @Test
    void deleteForgets() {
        proxy.findById(scrum.getId());
        proxy.delete(scrum.getId());
        assertTrue(proxy.findById(scrum.getId()).isEmpty());
    }
}
