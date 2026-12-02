package com.flowtrack.issue;

import com.flowtrack.api.HistoryEntry;
import com.flowtrack.api.HistoryService;
import com.flowtrack.db.Database;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

// Reads the history of an issue and writes it as sentences, with names read from the database.
public final class HistoryServiceImpl implements HistoryService {

    private final Database db;
    private final HistoryRepository history;
    private final HistoryDescriber describer;

    public HistoryServiceImpl(Database db, HistoryRepository history) {
        this.db = db;
        this.history = history;
        this.describer = new HistoryDescriber(new HistoryDescriber.Names() {
            public String user(long id) {
                return name("SELECT display_name FROM users WHERE id = ?", id, "user " + id);
            }

            public String state(long id) {
                return name("SELECT name FROM states WHERE id = ?", id, "state " + id);
            }

            public String sprint(long id) {
                return name("SELECT name FROM sprints WHERE id = ?", id, "sprint " + id);
            }

            public String component(long id) {
                return name("SELECT name FROM components WHERE id = ?", id, "component " + id);
            }
        });
    }

    @Override
    public List<HistoryEntry> historyOf(long issueId) {
        return db.withConnection(c -> history.findByIssue(c, issueId));
    }

    @Override
    public String describe(HistoryEntry entry) {
        String key = name("SELECT issue_key FROM issues WHERE id = ?", entry.issueId(), "issue " + entry.issueId());
        return describer.describe(entry, key);
    }

    // A deleted user or sprint keeps a readable fallback instead of breaking the History tab.
    private String name(String sql, long id, String fallback) {
        return db.withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getString(1) : fallback;
                }
            }
        });
    }
}
