package com.flowtrack.sprint;

import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;

/*
 * State pattern: what a sprint may do depends on its status. Instead of "if (status == ...)"
 * everywhere, each status is a class that answers for itself. A sprint only moves forward:
 * PLANNED -> ACTIVE -> CLOSED.
 */
public interface SprintState {

    SprintStatus status();

    // Dates, goal and capacity can be changed.
    boolean canEdit();

    // Issues can be added to or removed from the sprint.
    boolean canChangeIssues();

    // Returns the started sprint, with the points committed at that moment. Throws when not allowed.
    Sprint start(Sprint sprint, int committedPoints);

    Sprint close(Sprint sprint);

    static SprintState of(SprintStatus status) {
        switch (status) {
            case PLANNED:
                return PlannedState.INSTANCE;
            case ACTIVE:
                return ActiveState.INSTANCE;
            default:
                return ClosedState.INSTANCE;
        }
    }

    static Sprint withStatus(Sprint s, SprintStatus status, Integer committed) {
        return new Sprint(s.id(), s.projectId(), s.name(), s.goal(), s.startDate(), s.endDate(), s.capacityPoints(),
                committed, status);
    }
}
