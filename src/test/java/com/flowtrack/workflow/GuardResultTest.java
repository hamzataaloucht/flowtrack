package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Issue;
import com.flowtrack.api.Role;
import com.flowtrack.api.Transition;
import com.flowtrack.api.User;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GuardResultTest {

    @Test
    void passHasNoMessage() {
        assertTrue(GuardResult.pass().passed());
        assertEquals("", GuardResult.pass().message());
    }

    @Test
    void failKeepsItsMessage() {
        GuardResult r = GuardResult.fail("Field 'Assignee' must be filled");
        assertFalse(r.passed());
        assertEquals("Field 'Assignee' must be filled", r.message());
    }

    @Test
    void failNeedsAMessage() {
        assertThrows(IllegalArgumentException.class, () -> GuardResult.fail(" "));
    }

    @Test
    void contextHasDefaults() {
        User u = new User(1, "amine", "Amine", Set.of(Role.DEVELOPER), true);
        GuardContext ctx = new GuardContext(Issue.builder().id(1).build(), u, new Transition(1, 1, 1, 2, "Start"), null);
        assertTrue(ctx.reviews().isEmpty());
        assertEquals("user 4", ctx.userNames().apply(4));
    }

    @Test
    void guardTypeFromName() {
        assertEquals(Optional.of(GuardType.APPROVED_REVIEW), GuardType.fromName("approved_review"));
        assertEquals(Optional.empty(), GuardType.fromName("MAGIC"));
        assertEquals("Assignee only", GuardType.ASSIGNEE_ONLY.label());
    }
}
