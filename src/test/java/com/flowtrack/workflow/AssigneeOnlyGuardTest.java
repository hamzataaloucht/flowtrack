package com.flowtrack.workflow;

import static com.flowtrack.workflow.GuardTestData.ADMIN;
import static com.flowtrack.workflow.GuardTestData.AMINE;
import static com.flowtrack.workflow.GuardTestData.HOUSSAM;
import static com.flowtrack.workflow.GuardTestData.context;
import static com.flowtrack.workflow.GuardTestData.issue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import org.junit.jupiter.api.Test;

class AssigneeOnlyGuardTest {

    private final AssigneeOnlyGuard guard = new AssigneeOnlyGuard();

    private Issue assignedTo(long userId) {
        Issue i = issue();
        i.setAssigneeId(userId);
        return i;
    }

    @Test
    void assigneePasses() {
        assertTrue(guard.evaluate(context(assignedTo(AMINE.id()), AMINE)).passed());
    }

    @Test
    void someoneElseFailsWithTheAssigneeName() {
        GuardResult r = guard.evaluate(context(assignedTo(AMINE.id()), HOUSSAM));
        assertFalse(r.passed());
        assertEquals("Only the assignee (amine) can move this issue", r.message());
    }

    @Test
    void adminIsNotTheAssigneeEither() {
        assertFalse(guard.evaluate(context(assignedTo(AMINE.id()), ADMIN)).passed());
    }

    @Test
    void nobodyAssignedPasses() {
        assertTrue(guard.evaluate(context(issue(), HOUSSAM)).passed());
    }

    @Test
    void emptyParameter() {
        assertEquals("", guard.parameter());
        assertEquals(GuardType.ASSIGNEE_ONLY, guard.type());
    }
}
