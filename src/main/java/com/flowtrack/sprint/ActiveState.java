package com.flowtrack.sprint;

import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.api.ValidationException;

final class ActiveState implements SprintState {

    static final ActiveState INSTANCE = new ActiveState();

    @Override
    public SprintStatus status() {
        return SprintStatus.ACTIVE;
    }

    // The committed scope is fixed once the sprint runs; only issues can still be added (scope change).
    @Override
    public boolean canEdit() {
        return false;
    }

    @Override
    public boolean canChangeIssues() {
        return true;
    }

    @Override
    public Sprint start(Sprint sprint, int committedPoints) {
        throw new ValidationException("'" + sprint.name() + "' is already active");
    }

    @Override
    public Sprint close(Sprint sprint) {
        return SprintState.withStatus(sprint, SprintStatus.CLOSED, sprint.committedPoints());
    }
}
