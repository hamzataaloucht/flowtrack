package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.flowtrack.api.HistoryEntry;
import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.NewIssueRequest;
import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.testutil.FakeWorkflowEngine;
import com.flowtrack.testutil.TestDb;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HistoryServiceImplTest {

    @Test
    void historyOfAnIssueAsSentences() {
        try (TestDb t = TestDb.fresh()) {
            long wf = t.workflow("Scrum", "To Do", "In Progress", "Done");
            User amine = new User(t.user("amine", Role.DEVELOPER), "amine", "Amine", Set.of(Role.DEVELOPER), true);
            long project = t.project("FT", wf, amine.id());
            Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
            IssueServiceImpl issues = new IssueServiceImpl(t.database(), new JdbcIssueRepository(), new JdbcProjectRepository(),
                    new JdbcHistoryRepository(), FakeWorkflowEngine.withStates("To Do", "In Progress", "Done"),
                    new IssueValidator(), clock);
            Issue i = issues.create(new NewIssueRequest(project, IssueType.BUG, "Login", "", null, null, null, null, null), amine);
            issues.moveTo(i.getId(), 2, amine);
            HistoryServiceImpl history = new HistoryServiceImpl(t.database(), new JdbcHistoryRepository());
            List<HistoryEntry> rows = history.historyOf(i.getId());
            assertEquals(List.of("Amine created FT-1", "Amine moved FT-1 from To Do to In Progress"),
                    rows.stream().map(history::describe).toList());
        }
    }
}
