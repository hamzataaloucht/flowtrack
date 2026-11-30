package com.flowtrack.api;

import java.util.List;
import java.util.Optional;

// Read access to sprints for the other parts. Planning (create, start, close) is in the sprint package.
public interface SprintService {

    Optional<Sprint> findById(long id);

    // Newest first.
    List<Sprint> findByProject(long projectId);

    // At most one sprint per project is ACTIVE. Used by the query "sprint = current".
    Optional<Sprint> activeSprint(long projectId);
}
