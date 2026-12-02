package com.flowtrack.workflow;

import com.flowtrack.api.Action;
import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueService;
import com.flowtrack.api.NotFoundException;
import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.Permissions;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/*
 * Approve or request changes on an issue. Every click is a new row; only the latest review
 * of each reviewer counts. You cannot review an issue assigned to yourself.
 */
public final class ReviewService {

    static final int MAX_COMMENT = 2000;

    private final ReviewRepository reviews;
    private final IssueService issues;
    private final Clock clock;

    public ReviewService(ReviewRepository reviews, IssueService issues, Clock clock) {
        this.reviews = reviews;
        this.issues = issues;
        this.clock = clock;
    }

    public Review submit(long issueId, ReviewDecision decision, String comment, User actor) {
        Permissions.require(actor, Action.REVIEW);
        Objects.requireNonNull(decision, "decision");
        Issue issue = issues.findById(issueId).orElseThrow(() -> NotFoundException.of("Issue", issueId));
        if (issue.getAssigneeId() != null && issue.getAssigneeId() == actor.id()) {
            throw new PermissionDeniedException(Action.REVIEW, "You cannot review an issue assigned to yourself");
        }
        String text = comment == null ? "" : comment.trim();
        if (decision == ReviewDecision.CHANGES_REQUESTED && text.isEmpty()) {
            throw new ValidationException("Say what should change");
        }
        if (text.length() > MAX_COMMENT) {
            throw new ValidationException("Comment is too long (max " + MAX_COMMENT + ")");
        }
        return reviews.insert(new Review(0, issueId, actor.id(), decision, text, clock.instant()));
    }

    public List<Review> reviewsOf(long issueId) {
        return reviews.findByIssue(issueId);
    }

    public int approvalCount(long issueId) {
        return (int) latestPerReviewer(issueId).values().stream().filter(Review::isApproval).count();
    }

    public boolean hasOpenChangeRequest(long issueId) {
        return latestPerReviewer(issueId).values().stream().anyMatch(r -> !r.isApproval());
    }

    // Reviews come oldest first, so a later review of the same person replaces the earlier one.
    private Map<Long, Review> latestPerReviewer(long issueId) {
        Map<Long, Review> latest = new HashMap<>();
        for (Review r : reviews.findByIssue(issueId)) {
            latest.put(r.reviewerId(), r);
        }
        return latest;
    }
}
