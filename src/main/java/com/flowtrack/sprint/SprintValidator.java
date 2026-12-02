package com.flowtrack.sprint;

import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/*
 * Rules S1 to S5 of a sprint being created or edited, checked against the other sprints of the project.
 * Returns every problem at once so the form can list them all.
 */
public final class SprintValidator {

    static final int MAX_NAME = 40;
    static final int MAX_DAYS = 28;
    static final int MAX_CAPACITY = 500;
    private static final DateTimeFormatter DAY_MONTH = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    public List<String> validate(Sprint s, List<Sprint> others) {
        List<String> errors = new ArrayList<>();
        String name = s.name().trim();
        // S1
        if (name.isEmpty()) {
            errors.add("Sprint name is required");
        } else if (name.length() > MAX_NAME) {
            errors.add("Sprint name is too long (max " + MAX_NAME + ")");
        } else if (others.stream().anyMatch(o -> o.id() != s.id() && o.name().trim().equalsIgnoreCase(name))) {
            errors.add("A sprint named '" + name + "' already exists");
        }
        // S2 and S3
        if (s.endDate().isBefore(s.startDate())) {
            errors.add("The end date must be after the start date");
        } else if (s.lengthInDays() > MAX_DAYS) {
            errors.add("A sprint lasts 1 to " + MAX_DAYS + " days");
        }
        // S4
        if (s.capacityPoints() < 0 || s.capacityPoints() > MAX_CAPACITY) {
            errors.add("Capacity must be between 0 and " + MAX_CAPACITY);
        }
        // S5
        if (!s.endDate().isBefore(s.startDate())) {
            for (Sprint o : others) {
                if (o.id() != s.id() && o.status() != SprintStatus.CLOSED && overlaps(s, o)) {
                    errors.add("Overlaps with '" + o.name() + "' (" + range(o.startDate(), o.endDate()) + ")");
                }
            }
        }
        return errors;
    }

    // Both ends are included: a sprint ending on the 10th overlaps one starting on the 10th.
    private static boolean overlaps(Sprint a, Sprint b) {
        return !a.startDate().isAfter(b.endDate()) && !b.startDate().isAfter(a.endDate());
    }

    // "10–21 Nov", or "28 Nov–5 Dec" across two months.
    static String range(LocalDate start, LocalDate end) {
        if (start.getMonth() == end.getMonth() && start.getYear() == end.getYear()) {
            return start.getDayOfMonth() + "–" + end.format(DAY_MONTH);
        }
        return start.format(DAY_MONTH) + "–" + end.format(DAY_MONTH);
    }
}
