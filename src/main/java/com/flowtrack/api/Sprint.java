package com.flowtrack.api;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

// A time box in which the team commits to a set of issues. Business rules (dates, overlap,
// capacity) are checked by the sprint service, which can then report every problem at once.
public record Sprint(long id, long projectId, String name, String goal,
                     LocalDate startDate, LocalDate endDate, int capacityPoints,
                     Integer committedPoints, SprintStatus status) {

    public Sprint {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(startDate, "startDate");
        Objects.requireNonNull(endDate, "endDate");
        Objects.requireNonNull(status, "status");
        goal = goal == null ? "" : goal;
    }

    // Both dates included: a sprint from Monday to Friday lasts 5 days.
    public int lengthInDays() {
        return (int) ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    public boolean contains(LocalDate day) {
        return !day.isBefore(startDate) && !day.isAfter(endDate);
    }
}
