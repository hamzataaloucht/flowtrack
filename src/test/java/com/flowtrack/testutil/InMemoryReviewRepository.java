package com.flowtrack.testutil;

import com.flowtrack.workflow.Review;
import com.flowtrack.workflow.ReviewRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class InMemoryReviewRepository implements ReviewRepository {

    private final List<Review> reviews = new ArrayList<>();

    @Override
    public Review insert(Review r) {
        Review saved = new Review(reviews.size() + 1, r.issueId(), r.reviewerId(), r.decision(), r.comment(), r.createdAt());
        reviews.add(saved);
        return saved;
    }

    @Override
    public List<Review> findByIssue(long issueId) {
        return reviews.stream().filter(r -> r.issueId() == issueId)
                .sorted(Comparator.comparing(Review::createdAt).thenComparingLong(Review::id)).toList();
    }
}
