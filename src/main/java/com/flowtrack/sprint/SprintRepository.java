package com.flowtrack.sprint;

import com.flowtrack.api.Sprint;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

// SQL over the table sprints. Every method takes the connection so a service can use one transaction.
public interface SprintRepository {

    Sprint insert(Connection c, Sprint sprint) throws SQLException;

    // Writes every field; startedAt / closedAt are set when the status becomes ACTIVE / CLOSED.
    void update(Connection c, Sprint sprint, Instant now) throws SQLException;

    Optional<Sprint> findById(Connection c, long id) throws SQLException;

    // Newest first (latest start date).
    List<Sprint> findByProject(Connection c, long projectId) throws SQLException;
}
