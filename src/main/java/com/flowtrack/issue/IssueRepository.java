package com.flowtrack.issue;

import com.flowtrack.api.Issue;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

// SQL over the tables issues and issue_labels.
public interface IssueRepository {

    // Returns a copy of the issue with its new id.
    Issue insert(Connection c, Issue issue) throws SQLException;

    // Every field, labels included.
    void update(Connection c, Issue issue) throws SQLException;

    void delete(Connection c, long id) throws SQLException;

    Optional<Issue> findById(Connection c, long id) throws SQLException;

    // Same order as ids; unknown ids are skipped.
    List<Issue> findByIds(Connection c, List<Long> ids) throws SQLException;

    List<Issue> findByProject(Connection c, long projectId) throws SQLException;

    List<Issue> findBySprint(Connection c, long sprintId) throws SQLException;

    // Not in a sprint and not resolved, highest priority first.
    List<Issue> findBacklog(Connection c, long projectId) throws SQLException;
}
