package com.flowtrack.workflow;

import java.util.List;

public interface ReviewRepository {

    // Returns the review with its new id.
    Review insert(Review review);

    // Oldest first.
    List<Review> findByIssue(long issueId);
}
