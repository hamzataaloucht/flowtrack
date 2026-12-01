package com.flowtrack.testutil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.State;
import com.flowtrack.workflow.DefaultWorkflows;
import com.flowtrack.workflow.Review;
import com.flowtrack.workflow.ReviewDecision;
import com.flowtrack.workflow.Workflow;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class InMemoryWorkflowRepositoryTest {

    @Test
    void saveGivesRealIdsAndKeepsTheShape() {
        InMemoryWorkflowRepository repo = new InMemoryWorkflowRepository();
        Workflow saved = repo.save(DefaultWorkflows.scrum());
        assertEquals(1, saved.getId());
        assertTrue(saved.states().stream().allMatch(s -> s.id() > 0 && s.workflowId() == 1));
        assertEquals("To Do", saved.initialState().orElseThrow().name());
        long inReview = saved.stateNamed("In Review").orElseThrow().id();
        long done = saved.stateNamed("Done").orElseThrow().id();
        assertEquals(2, saved.guardsOf(saved.transitionBetween(inReview, done).orElseThrow().id()).size());
        State first = saved.states().get(0);
        assertEquals(saved.getId(), repo.findByStateId(first.id()).orElseThrow().getId());
        assertEquals("Scrum", repo.findAll().get(0).name());
    }

    @Test
    void reviewsComeBackOldestFirstForTheirIssue() {
        InMemoryReviewRepository repo = new InMemoryReviewRepository();
        Instant t = Instant.parse("2026-12-01T10:00:00Z");
        repo.insert(new Review(0, 7, 4, ReviewDecision.CHANGES_REQUESTED, "", t.plusSeconds(60)));
        repo.insert(new Review(0, 7, 5, ReviewDecision.APPROVED, "", t));
        repo.insert(new Review(0, 8, 5, ReviewDecision.APPROVED, "", t));
        assertEquals(2, repo.findByIssue(7).size());
        assertEquals(5, repo.findByIssue(7).get(0).reviewerId());
    }
}
