package com.flowtrack.sprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import com.flowtrack.api.ValidationException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class SprintStateTest {

    private static Sprint sprint(SprintStatus status) {
        return new Sprint(1, 1, "Sprint 1", "", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 10), 30, null, status);
    }

    @Test
    void plannedCanStartAndRecordsCommittedPoints() {
        Sprint started = SprintState.of(SprintStatus.PLANNED).start(sprint(SprintStatus.PLANNED), 21);
        assertEquals(SprintStatus.ACTIVE, started.status());
        assertEquals(Integer.valueOf(21), started.committedPoints());
        assertTrue(SprintState.of(SprintStatus.PLANNED).canEdit());
    }

    @Test
    void activeCanCloseButNotStartAgain() {
        SprintState active = SprintState.of(SprintStatus.ACTIVE);
        assertEquals(SprintStatus.CLOSED, active.close(sprint(SprintStatus.ACTIVE)).status());
        assertEquals("'Sprint 1' is already active",
                assertThrows(ValidationException.class, () -> active.start(sprint(SprintStatus.ACTIVE), 3)).getMessage());
        assertFalse(active.canEdit());
        assertTrue(active.canChangeIssues());
    }

    @Test
    void plannedCannotCloseAndClosedCannotDoAnything() {
        assertEquals("Start 'Sprint 1' before closing it",
                assertThrows(ValidationException.class, () -> SprintState.of(SprintStatus.PLANNED).close(sprint(SprintStatus.PLANNED))).getMessage());
        SprintState closed = SprintState.of(SprintStatus.CLOSED);
        assertThrows(ValidationException.class, () -> closed.start(sprint(SprintStatus.CLOSED), 0));
        assertThrows(ValidationException.class, () -> closed.close(sprint(SprintStatus.CLOSED)));
        assertFalse(closed.canChangeIssues());
    }

    @Test
    void eachStatusHasItsState() {
        for (SprintStatus s : SprintStatus.values()) {
            assertEquals(s, SprintState.of(s).status());
        }
    }
}
