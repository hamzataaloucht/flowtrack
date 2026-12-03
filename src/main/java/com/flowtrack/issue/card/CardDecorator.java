package com.flowtrack.issue.card;

import java.util.ArrayList;
import java.util.List;

/*
 * Decorator pattern: a decorator is a card that wraps another card and adds one badge.
 * Badges can be stacked in any order (priority, points, assignee, labels) without
 * writing one class per combination, and a user setting can turn each one on or off.
 */
public abstract class CardDecorator implements CardContent {

    private final CardContent inner;

    protected CardDecorator(CardContent inner) {
        this.inner = inner;
    }

    @Override
    public String title() {
        return inner.title();
    }

    @Override
    public List<String> badges() {
        List<String> all = new ArrayList<>(inner.badges());
        String mine = badge();
        if (mine != null) {
            all.add(mine);
        }
        return all;
    }

    // The badge this decorator adds, or null when it has nothing to show.
    protected abstract String badge();
}
