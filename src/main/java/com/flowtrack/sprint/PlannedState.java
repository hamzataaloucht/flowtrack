package com.flowtrack.sprint;

import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.api.ValidationException;

final class PlannedState implements SprintState {

    static final PlannedState INSTANCE = new PlannedState();

    @Override
    public SprintStatus status() {
        return SprintStatus.PLANNED;
    }

    @Override
    public boolean canEdit() {
        return true;
    }

    @Override
    public boolean canChangeIssues() {
        return true;
    }

    @Override
    public Sprint start(Sprint sprint, int committedPoints) {
        return SprintState.withStatus(sprint, SprintStatus.ACTIVE, committedPoints);
    }

    @Override
    public Sprint close(Sprint sprint) {
        throw new ValidationException("Start '" + sprint.name() + "' before closing it");
    }
}
