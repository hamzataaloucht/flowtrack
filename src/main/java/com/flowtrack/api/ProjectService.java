package com.flowtrack.api;

import java.util.List;
import java.util.Optional;

// Create and read projects.
public interface ProjectService {

    // Needs CREATE_PROJECT. The key is 2 to 5 capital letters and must be unique.
    Project create(String name, String key, String description, long workflowId, User actor);

    // Sorted by name.
    List<Project> findAll();

    Optional<Project> findById(long id);

    Optional<Project> findByKey(String key);
}
