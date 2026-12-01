package com.flowtrack.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.flowtrack.api.Role;
import com.flowtrack.api.ValidationException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GuardRuleFactoryTest {

    // What the repository reads back must be what it wrote: type + parameter survive a round trip.
    @Test
    void roundTripForEveryType() {
        List<GuardRule> guards = List.of(new RequiredFieldGuard(IssueField.STORY_POINTS),
                new RequiredRoleGuard(Role.REVIEWER), new ApprovedReviewGuard(2), new AssigneeOnlyGuard());
        for (GuardRule g : guards) {
            assertEquals(g, GuardRuleFactory.create(g.type().name(), g.parameter()));
        }
    }

    @Test
    void parametersIgnoreCaseAndSpaces() {
        assertEquals(new RequiredRoleGuard(Role.ADMIN), GuardRuleFactory.create(GuardType.REQUIRED_ROLE, " admin "));
        assertInstanceOf(AssigneeOnlyGuard.class, GuardRuleFactory.create(GuardType.ASSIGNEE_ONLY, null));
    }

    @ParameterizedTest
    @CsvSource({"0", "6", "two", "''"})
    void badApprovalCountIsRefused(String parameter) {
        ValidationException e = assertThrows(ValidationException.class,
                () -> GuardRuleFactory.create(GuardType.APPROVED_REVIEW, parameter));
        assertEquals(List.of("Minimum approvals must be 1 to 5"), e.errors());
    }

    @Test
    void unknownRoleFieldOrTypeIsRefused() {
        assertEquals("Unknown role 'BOSS'", assertThrows(ValidationException.class,
                () -> GuardRuleFactory.create(GuardType.REQUIRED_ROLE, "BOSS")).getMessage());
        assertEquals("Unknown field 'colour'", assertThrows(ValidationException.class,
                () -> GuardRuleFactory.create(GuardType.REQUIRED_FIELD, "colour")).getMessage());
        assertEquals("Unknown guard type 'MAGIC'", assertThrows(ValidationException.class,
                () -> GuardRuleFactory.create("MAGIC", "")).getMessage());
    }
}
