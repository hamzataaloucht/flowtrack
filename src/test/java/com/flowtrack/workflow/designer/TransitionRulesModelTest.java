package com.flowtrack.workflow.designer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Role;
import com.flowtrack.workflow.ApprovedReviewGuard;
import com.flowtrack.workflow.AssigneeOnlyGuard;
import com.flowtrack.workflow.GuardRule;
import com.flowtrack.workflow.IssueField;
import com.flowtrack.workflow.RequiredFieldGuard;
import com.flowtrack.workflow.RequiredRoleGuard;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TransitionRulesModelTest {

    @Test
    void noRule_givesAnEmptyList() {
        TransitionRulesModel m = TransitionRulesModel.of(List.of());
        assertEquals(List.of(), m.toGuards());
        assertEquals("no rule", m.summary());
        assertEquals(Optional.empty(), m.requiredRole());
    }

    @Test
    void readsTheExistingRules_andGivesThemBack() {
        List<GuardRule> approve = List.of(new RequiredRoleGuard(Role.REVIEWER), new ApprovedReviewGuard(1));
        TransitionRulesModel m = TransitionRulesModel.of(approve);
        assertEquals(Optional.of(Role.REVIEWER), m.requiredRole());
        assertEquals(1, m.approvals());
        assertFalse(m.isAssigneeOnly());
        assertEquals(approve, m.toGuards());
        assertEquals("Only a Reviewer; Needs 1 approved review", m.summary());
    }

    @Test
    void everyKindOfRule_inAFixedOrder() {
        TransitionRulesModel m = TransitionRulesModel.of(List.of());
        m.setApprovals("2");
        m.setAssigneeOnly(true);
        m.setRequiredRole(Role.DEVELOPER);
        m.setRequired(IssueField.STORY_POINTS, true);
        m.setRequired(IssueField.ASSIGNEE, true);
        assertEquals(List.of(new RequiredFieldGuard(IssueField.ASSIGNEE), new RequiredFieldGuard(IssueField.STORY_POINTS),
                new RequiredRoleGuard(Role.DEVELOPER), new AssigneeOnlyGuard(), new ApprovedReviewGuard(2)), m.toGuards());
        assertTrue(m.isRequired(IssueField.ASSIGNEE));
    }

    @Test
    void unticking_removesTheRule() {
        TransitionRulesModel m = TransitionRulesModel.of(List.of(new RequiredFieldGuard(IssueField.ASSIGNEE),
                new AssigneeOnlyGuard(), new RequiredRoleGuard(Role.ADMIN)));
        m.setRequired(IssueField.ASSIGNEE, false);
        m.setAssigneeOnly(false);
        m.setRequiredRole(null);
        assertEquals(List.of(), m.toGuards());
    }

    @Test
    void approvals_mustBeANumberFrom0To5() {
        TransitionRulesModel m = TransitionRulesModel.of(List.of());
        m.setApprovals(" ");
        assertEquals(0, m.approvals());
        m.setApprovals("0");
        assertTrue(m.errors().isEmpty());
        for (String bad : List.of("6", "-1", "two")) {
            m.setApprovals(bad);
            assertEquals(List.of("Approved reviews: a number from 0 to 5"), m.errors());
            assertEquals("no rule", m.summary());
            assertThrows(IllegalStateException.class, m::toGuards);
        }
    }
}
