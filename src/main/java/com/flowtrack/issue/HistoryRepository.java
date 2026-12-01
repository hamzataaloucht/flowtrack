package com.flowtrack.issue;

import com.flowtrack.api.HistoryEntry;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

// The table issue_history: rows are only inserted, never updated.
public interface HistoryRepository {

    HistoryEntry insert(Connection c, HistoryEntry entry) throws SQLException;

    // Oldest first.
    List<HistoryEntry> findByIssue(Connection c, long issueId) throws SQLException;
}
