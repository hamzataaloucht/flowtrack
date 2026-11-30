package com.flowtrack.api;

import java.time.Instant;
import java.util.Objects;

// A project groups issues and uses exactly one workflow. Key rules are checked by the project service.
public record Project(long id, String key, String name, String description,
                      long workflowId, long leadId, Instant createdAt) {

    public Project {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(name, "name");
        description = description == null ? "" : description;
    }

    // "FT" + 12 -> "FT-12"
    public String issueKey(int number) {
        return key + "-" + number;
    }
}
