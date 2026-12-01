package com.flowtrack.workflow;

import static com.flowtrack.workflow.GuardTestData.AMINE;
import static com.flowtrack.workflow.GuardTestData.context;
import static com.flowtrack.workflow.GuardTestData.issue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import org.junit.jupiter.api.Test;

class RequiredFieldGuardTest {

    private final RequiredFieldGuard needsAssignee = new RequiredFieldGuard(IssueField.ASSIGNEE);

    @Test
    void passesWhenTheFieldIsFilled() {
        Issue assigned = issue();
        assigned.setAssigneeId(3L);
        assertTrue(needsAssignee.evaluate(context(assigned, AMINE)).passed());
    }

    @Test
    void failsWithTheExactMessage() {
        GuardResult r = needsAssignee.evaluate(context(issue(), AMINE));
        assertFalse(r.passed());
        assertEquals("Field 'Assignee' must be filled", r.message());
    }

    @Test
    void storyPointsMessageUsesTheLabel() {
        GuardResult r = new RequiredFieldGuard(IssueField.STORY_POINTS).evaluate(context(issue(), AMINE));
        assertEquals("Field 'Story points' must be filled", r.message());
    }

    @Test
    void typeParameterAndDescription() {
        assertEquals(GuardType.REQUIRED_FIELD, needsAssignee.type());
        assertEquals("ASSIGNEE", needsAssignee.parameter());
        assertEquals("Assignee must be filled", needsAssignee.describe());
    }
}
