package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.flowtrack.api.Issue;
import com.flowtrack.api.IssueType;
import com.flowtrack.api.Priority;
import com.flowtrack.testutil.FakeWorkflowEngine;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class IssueCsvExporterTest {

    private final FakeWorkflowEngine engine = FakeWorkflowEngine.withStates("To Do", "In Progress", "Done");
    private final IssueCsvExporter exporter = new IssueCsvExporter(engine, id -> id == 3 ? "Amine" : "Yahya");

    @Test
    void emptyBoard_givesOnlyTheHeader() {
        assertEquals(IssueCsvExporter.HEADER + "\n", exporter.export(List.of()));
    }

    @Test
    void oneLinePerIssue() {
        Issue bug = Issue.builder().key("FT-1").type(IssueType.BUG).title("Crash on start").priority(Priority.HIGHEST)
                .stateId(3).assigneeId(3L).storyPoints(5).labels(Set.of("ui", "auth"))
                .createdAt(Instant.parse("2026-12-01T09:00:00Z")).resolvedAt(Instant.parse("2026-12-03T10:00:00Z"))
                .build();
        Issue task = Issue.builder().key("FT-2").type(IssueType.TASK).title("Docs").priority(Priority.LOW).stateId(1)
                .build();
        String[] lines = exporter.export(List.of(bug, task)).split("\n");
        assertEquals(3, lines.length);
        assertEquals("FT-1,Bug,Crash on start,Highest,Done,Amine,5,auth ui,2026-12-01T09:00:00Z,2026-12-03T10:00:00Z",
                lines[1]);
        assertEquals("FT-2,Task,Docs,Low,To Do,,,,,", lines[2]);
    }

    @Test
    void specialCharacters_areQuoted() {
        assertEquals("plain", IssueCsvExporter.cell("plain"));
        assertEquals("\"a, b\"", IssueCsvExporter.cell("a, b"));
        assertEquals("\"say \"\"hi\"\"\"", IssueCsvExporter.cell("say \"hi\""));
        assertEquals("\"two\nlines\"", IssueCsvExporter.cell("two\nlines"));
        assertEquals("\"cr\rhere\"", IssueCsvExporter.cell("cr\rhere"));
        assertEquals("", IssueCsvExporter.cell(null));
    }
}
