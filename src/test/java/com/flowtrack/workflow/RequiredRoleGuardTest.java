package com.flowtrack.workflow;

import static com.flowtrack.workflow.GuardTestData.ADMIN;
import static com.flowtrack.workflow.GuardTestData.AMINE;
import static com.flowtrack.workflow.GuardTestData.HOUSSAM;
import static com.flowtrack.workflow.GuardTestData.context;
import static com.flowtrack.workflow.GuardTestData.issue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RequiredRoleGuardTest {

    private final RequiredRoleGuard reviewerOnly = new RequiredRoleGuard(Role.REVIEWER);

    @Test
    void passesWithTheRole() {
        assertTrue(reviewerOnly.evaluate(context(issue(), HOUSSAM)).passed());
    }

    @Test
    void adminAlwaysPasses() {
        assertTrue(reviewerOnly.evaluate(context(issue(), ADMIN)).passed());
    }

    @Test
    void failsWithTheExactMessage() {
        assertEquals("Only a Reviewer can do this (you are Developer)",
                reviewerOnly.evaluate(context(issue(), AMINE)).message());
    }

    @Test
    void messageListsEveryRoleAndUsesAn() {
        User both = new User(9, "sara", "Sara", Set.of(Role.DEVELOPER, Role.REPORTER), true);
        assertEquals("Only an Admin can do this (you are Reporter, Developer)",
                new RequiredRoleGuard(Role.ADMIN).evaluate(context(issue(), both)).message());
    }

    @Test
    void typeParameterAndDescription() {
        assertEquals(GuardType.REQUIRED_ROLE, reviewerOnly.type());
        assertEquals("REVIEWER", reviewerOnly.parameter());
        assertEquals("Only a Reviewer", reviewerOnly.describe());
    }
}
