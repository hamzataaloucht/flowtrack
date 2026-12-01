package com.flowtrack.workflow;

import static com.flowtrack.workflow.GuardTestData.ADMIN;
import static com.flowtrack.workflow.GuardTestData.AMINE;
import static com.flowtrack.workflow.GuardTestData.HOUSSAM;
import static com.flowtrack.workflow.GuardTestData.YAHYA;
import static com.flowtrack.workflow.GuardTestData.context;
import static com.flowtrack.workflow.GuardTestData.issue;
import static com.flowtrack.workflow.GuardTestData.review;
import static com.flowtrack.workflow.ReviewDecision.APPROVED;
import static com.flowtrack.workflow.ReviewDecision.CHANGES_REQUESTED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ApprovedReviewGuardTest {

    private final ApprovedReviewGuard oneApproval = new ApprovedReviewGuard(1);

    private GuardResult evaluate(ApprovedReviewGuard guard, Review... reviews) {
        return guard.evaluate(context(issue(), AMINE, List.of(reviews)));
    }

    @Test
    void noReviewFails() {
        assertEquals("Needs 1 approved review (has 0)", evaluate(oneApproval).message());
    }

    @Test
    void oneApprovalPasses() {
        assertTrue(evaluate(oneApproval, review(1, HOUSSAM, APPROVED, 0)).passed());
    }

    @Test
    void approveThenChangesRequestedBySameReviewerFails() {
        GuardResult r = evaluate(oneApproval, review(1, HOUSSAM, APPROVED, 0), review(2, HOUSSAM, CHANGES_REQUESTED, 5));
        assertEquals("Changes requested by Houssam are still open", r.message());
    }

    @Test
    void changesRequestedThenApprovedBySameReviewerPasses() {
        assertTrue(evaluate(oneApproval, review(1, HOUSSAM, CHANGES_REQUESTED, 0), review(2, HOUSSAM, APPROVED, 5)).passed());
    }

    @Test
    void oneApprovesAnotherRequestsChangesFails() {
        GuardResult r = evaluate(oneApproval, review(1, HOUSSAM, APPROVED, 0), review(2, YAHYA, CHANGES_REQUESTED, 1));
        assertEquals("Changes requested by Yahya are still open", r.message());
    }

    @Test
    void sameReviewerApprovingTwiceCountsOnce() {
        GuardResult r = evaluate(new ApprovedReviewGuard(2), review(1, HOUSSAM, APPROVED, 0), review(2, HOUSSAM, APPROVED, 3));
        assertEquals("Needs 2 approved reviews (has 1)", r.message());
    }

    @Test
    void twoReviewersGiveTwoApprovals() {
        assertTrue(evaluate(new ApprovedReviewGuard(2), review(1, HOUSSAM, APPROVED, 0), review(2, YAHYA, APPROVED, 1)).passed());
    }

    @Test
    void orderOfTheListDoesNotMatterOnlyTheTime() {
        GuardResult r = evaluate(oneApproval, review(2, HOUSSAM, CHANGES_REQUESTED, 5), review(1, HOUSSAM, APPROVED, 0));
        assertEquals("Changes requested by Houssam are still open", r.message());
    }

    @Test
    void adminHasNoBypass() {
        assertEquals("Needs 1 approved review (has 0)", oneApproval.evaluate(context(issue(), ADMIN)).message());
    }

    @Test
    void minimumMustBeOneToFive() {
        assertThrows(IllegalArgumentException.class, () -> new ApprovedReviewGuard(0));
        assertThrows(IllegalArgumentException.class, () -> new ApprovedReviewGuard(6));
        assertEquals("2", new ApprovedReviewGuard(2).parameter());
        assertEquals("Needs 1 approved review", oneApproval.describe());
        assertEquals(GuardType.APPROVED_REVIEW, oneApproval.type());
    }
}
