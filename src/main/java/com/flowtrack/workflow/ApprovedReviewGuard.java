package com.flowtrack.workflow;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 * The issue needs enough approvals and no open change request.
 * Only the latest review of each reviewer counts: if Amine approves and then requests changes,
 * his change request is open. No admin bypass: even an admin cannot skip the review.
 */
public record ApprovedReviewGuard(int minimumApprovals) implements GuardRule {

    public ApprovedReviewGuard {
        if (minimumApprovals < 1 || minimumApprovals > 5) {
            throw new IllegalArgumentException("Minimum approvals must be 1 to 5");
        }
    }

    @Override
    public GuardResult evaluate(GuardContext context) {
        Map<Long, Review> latest = latestPerReviewer(context.reviews());
        List<String> requesters = new ArrayList<>();
        int approvals = 0;
        for (Review r : latest.values()) {
            if (r.isApproval()) {
                approvals++;
            } else {
                requesters.add(capitalize(context.userNames().apply(r.reviewerId())));
            }
        }
        if (!requesters.isEmpty()) {
            return GuardResult.fail("Changes requested by " + String.join(", ", requesters) + " are still open");
        }
        if (approvals < minimumApprovals) {
            String word = minimumApprovals == 1 ? "review" : "reviews";
            return GuardResult.fail("Needs " + minimumApprovals + " approved " + word + " (has " + approvals + ")");
        }
        return GuardResult.pass();
    }

    @Override
    public GuardType type() {
        return GuardType.APPROVED_REVIEW;
    }

    @Override
    public String parameter() {
        return String.valueOf(minimumApprovals);
    }

    @Override
    public String describe() {
        return minimumApprovals == 1 ? "Needs 1 approved review" : "Needs " + minimumApprovals + " approved reviews";
    }

    // Reviews sorted by time (then id), so a later review of the same person replaces the earlier one.
    private static Map<Long, Review> latestPerReviewer(List<Review> reviews) {
        List<Review> sorted = new ArrayList<>(reviews);
        sorted.sort(Comparator.comparing(Review::createdAt).thenComparingLong(Review::id));
        Map<Long, Review> latest = new LinkedHashMap<>();
        for (Review r : sorted) {
            latest.remove(r.reviewerId());
            latest.put(r.reviewerId(), r);
        }
        return latest;
    }

    private static String capitalize(String name) {
        return name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }
}
