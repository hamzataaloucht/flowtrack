package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.State;
import java.util.List;
import org.junit.jupiter.api.Test;

class DefaultWorkflowsTest {

    @Test
    void scrumHasFourStatesAndSixTransitions() {
        Workflow scrum = DefaultWorkflows.scrum();
        assertEquals("Scrum", scrum.getName());
        assertEquals(List.of("To Do", "In Progress", "In Review", "Done"), scrum.states().stream().map(State::name).toList());
        assertEquals(6, scrum.transitions().size());
        assertEquals("To Do", scrum.initialState().orElseThrow().name());
        assertTrue(scrum.isDefault());
    }

    @Test
    void bugTrackingHasSixStatesAndSevenTransitions() {
        Workflow bugs = DefaultWorkflows.bugTracking();
        assertEquals(6, bugs.states().size());
        assertEquals(7, bugs.transitions().size());
        assertEquals("Open", bugs.initialState().orElseThrow().name());
    }

    @Test
    void bothAreValid() {
        WorkflowValidator validator = new WorkflowValidator();
        for (WorkflowFactory f : DefaultWorkflows.factories()) {
            assertEquals(List.of(), validator.validate(f.create()));
        }
    }

    @Test
    void approveNeedsAReviewerAndAnApprovedReview() {
        Workflow scrum = DefaultWorkflows.scrum();
        long inReview = scrum.stateNamed("In Review").orElseThrow().id();
        long done = scrum.stateNamed("Done").orElseThrow().id();
        List<GuardRule> guards = scrum.guardsOf(scrum.transitionBetween(inReview, done).orElseThrow().id());
        assertEquals(List.of(GuardType.REQUIRED_ROLE, GuardType.APPROVED_REVIEW), guards.stream().map(GuardRule::type).toList());
    }

    @Test
    void eachCallGivesANewUnsavedWorkflow() {
        Workflow a = DefaultWorkflows.scrum();
        Workflow b = DefaultWorkflows.scrum();
        assertNotSame(a, b);
        assertEquals(0, a.getId());
        assertTrue(a.states().stream().allMatch(s -> s.id() < 0));
    }
}
