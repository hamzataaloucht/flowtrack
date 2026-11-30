package com.flowtrack.api;

import java.util.Locale;
import java.util.Optional;

// Stored as its level (1-5) so that "priority >= high" is a simple comparison in SQL.
public enum Priority {
    LOWEST(1, "Lowest"),
    LOW(2, "Low"),
    MEDIUM(3, "Medium"),
    HIGH(4, "High"),
    HIGHEST(5, "Highest");

    private final int level;
    private final String label;

    Priority(int level, String label) {
        this.level = level;
        this.label = label;
    }

    public int level() {
        return level;
    }

    public String label() {
        return label;
    }

    public static Priority fromLevel(int level) {
        for (Priority p : values()) {
            if (p.level == level) {
                return p;
            }
        }
        throw new IllegalArgumentException("Priority level must be 1 to 5, was " + level);
    }

    public static Optional<Priority> fromName(String s) {
        if (s == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(valueOf(s.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
