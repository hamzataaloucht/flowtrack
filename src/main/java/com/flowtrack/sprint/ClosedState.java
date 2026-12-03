package com.flowtrack.sprint;

import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.api.ValidationException;

final class ClosedState implements SprintState {

    static final ClosedState INSTANCE = new ClosedState();

    @Override
    public SprintStatus status() {
        return SprintStatus.CLOSED;
    }

    @Override
    public boolean canEdit() {
        return false;
    }

    @Override
    public boolean canChangeIssues() {
        return false;
    }

    @Override
    public Sprint start(Sprint sprint, int committedPoints) {
        throw new ValidationException("'" + sprint.name() + "' is closed");
    }

    @Override
    public Sprint close(Sprint sprint) {
        throw new ValidationException("'" + sprint.name() + "' is already closed");
    }
}
