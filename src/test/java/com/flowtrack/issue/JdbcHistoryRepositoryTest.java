package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.flowtrack.api.HistoryEntry;
import com.flowtrack.api.HistoryField;
import com.flowtrack.api.Issue;
import com.flowtrack.api.Role;
import com.flowtrack.testutil.TestDb;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class JdbcHistoryRepositoryTest {

    @Test
    void rowsAreStoredAsGivenAndReadOldestFirst() {
        try (TestDb t = TestDb.fresh()) {
            long user = t.user("amine", Role.DEVELOPER);
            long wf = t.workflow("Scrum", "To Do", "Done");
            long project = t.project("FT", wf, user);
            Instant at = Instant.parse("2026-12-01T10:00:00Z");
            Issue issue = t.database().inTransaction(c -> new JdbcIssueRepository().insert(c, Issue.builder().projectId(project)
                    .key("FT-1").title("t").stateId(t.stateIds(wf).get(0)).reporterId(user).createdAt(at).updatedAt(at).build()));
            JdbcHistoryRepository repo = new JdbcHistoryRepository();
            t.database().inTransaction(c -> {
                repo.insert(c, new HistoryEntry(0, issue.getId(), user, HistoryField.PRIORITY, "3", "4", at.plusSeconds(60)));
                return repo.insert(c, new HistoryEntry(0, issue.getId(), user, HistoryField.CREATED, null, null, at));
            });
            List<HistoryEntry> rows = t.database().withConnection(c -> repo.findByIssue(c, issue.getId()));
            assertEquals(List.of(HistoryField.CREATED, HistoryField.PRIORITY), rows.stream().map(HistoryEntry::field).toList());
            assertNull(rows.get(0).oldValue());
            assertEquals("4", rows.get(1).newValue());
        }
    }
}
