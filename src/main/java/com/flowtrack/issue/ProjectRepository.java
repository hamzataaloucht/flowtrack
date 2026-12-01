package com.flowtrack.issue;

import com.flowtrack.api.Project;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

// Every method takes the connection, so a service can do several of them in one transaction.
public interface ProjectRepository {

    // Returns the project with its new id.
    Project insert(Connection c, Project project) throws SQLException;

    Optional<Project> findById(Connection c, long id) throws SQLException;

    Optional<Project> findByKey(Connection c, String key) throws SQLException;

    // Sorted by name.
    List<Project> findAll(Connection c) throws SQLException;

    // 1, 2, 3... for FT-1, FT-2, FT-3. Must run inside the transaction that inserts the issue.
    int nextIssueNumber(Connection c, long projectId) throws SQLException;
}
