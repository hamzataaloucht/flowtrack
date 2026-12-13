package com.flowtrack.issue;

import com.flowtrack.api.Action;
import com.flowtrack.api.FlowTrackException;
import com.flowtrack.api.Issue;
import com.flowtrack.api.Permissions;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.workflow.ReviewDecision;
import com.flowtrack.workflow.ReviewService;
import java.util.Optional;

/*
 * The "Review" box of the details panel, without JavaFX: who may review, the approve /
 * request changes actions (the message to show, or empty when it worked) and a one-line summary.
 * An approved review is what the "Approve" move of the Scrum workflow waits for.
 */
public final class ReviewModel {

    private final ReviewService reviews;

    public ReviewModel(ReviewService reviews) {
        this.reviews = reviews;
    }

    // Reviewers and admins, but not on an issue assigned to themselves.
    public boolean canReview(Issue issue, User viewer) {
        return Permissions.can(viewer, Action.REVIEW)
                && (issue.getAssigneeId() == null || issue.getAssigneeId() != viewer.id());
    }

    // Why the buttons are hidden, shown under the summary.
    public Optional<String> whyNot(Issue issue, User viewer) {
        if (!Permissions.can(viewer, Action.REVIEW)) {
            return Optional.of("Only a Reviewer or an Admin can review");
        }
        if (issue.getAssigneeId() != null && issue.getAssigneeId() == viewer.id()) {
            return Optional.of("You cannot review an issue assigned to yourself");
        }
        return Optional.empty();
    }

    public Optional<String> approve(long issueId, String comment, User reviewer) {
        return submit(issueId, ReviewDecision.APPROVED, comment, reviewer);
    }

    public Optional<String> requestChanges(long issueId, String comment, User reviewer) {
        return submit(issueId, ReviewDecision.CHANGES_REQUESTED, comment, reviewer);
    }

    // "1 approval · changes requested" / "No review yet"
    public String summary(long issueId) {
        if (reviews.reviewsOf(issueId).isEmpty()) {
            return "No review yet";
        }
        int approvals = reviews.approvalCount(issueId);
        String text = approvals + (approvals == 1 ? " approval" : " approvals");
        return reviews.hasOpenChangeRequest(issueId) ? text + " · changes requested" : text;
    }

    private Optional<String> submit(long issueId, ReviewDecision decision, String comment, User reviewer) {
        try {
            reviews.submit(issueId, decision, comment, reviewer);
            return Optional.empty();
        } catch (ValidationException e) {
            return Optional.of(String.join("\n", e.errors()));
        } catch (FlowTrackException e) {
            return Optional.of(e.getMessage());
        }
    }
}
