package com.flowtrack.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SqlTranslatorTest {

    private static final String START = "SELECT i.id FROM issues i WHERE i.project_id = ? AND ";
    private static final String END = " ORDER BY i.updated_at DESC, i.id LIMIT 500";
    // Context of the examples: project 1, current user id 3, today 3 November 2026.
    private static final QueryContext CTX = new QueryContext(1, new User(3, "amine", "Amine", Set.of(Role.DEVELOPER), true),
            LocalDate.of(2026, 11, 3));

    private static SqlQuery sql(String text) {
        return SqlTranslator.translate(Parser.parse(text), CTX);
    }

    private static String condition(String text) {
        String s = sql(text).sql();
        return s.substring(START.length(), s.length() - END.length());
    }

    private static String params(String text) {
        List<Object> p = sql(text).parameters();
        return p.subList(1, p.size()).toString();
    }

    // The translation table of the specification (plus the cases it implies).
    @ParameterizedTest
    @CsvSource(delimiterString = "|", quoteCharacter = '`', value = {
        "status = Open|i.state_id IN (SELECT s.id FROM states s WHERE s.name = ? COLLATE NOCASE)|[Open]",
        "type = bug|i.type = ?|[BUG]",
        "priority >= High|i.priority >= ?|[4]",
        "assignee = me|i.assignee_id = ?|[3]",
        "assignee = amine|i.assignee_id = (SELECT u.id FROM users u WHERE u.username = ? COLLATE NOCASE)|[amine]",
        "assignee != amine|(i.assignee_id IS NULL OR NOT i.assignee_id = (SELECT u.id FROM users u WHERE u.username = ? COLLATE NOCASE))|[amine]",
        "assignee IS EMPTY|i.assignee_id IS NULL|[]",
        "label IN (ui, backend)|(EXISTS (SELECT 1 FROM issue_labels l WHERE l.issue_id = i.id AND l.label = ?) OR EXISTS (SELECT 1 FROM issue_labels l WHERE l.issue_id = i.id AND l.label = ?))|[ui, backend]",
        "points > 3|i.story_points > ?|[3]",
        "created >= -7d|substr(i.created_at, 1, 10) >= ?|[2026-10-27]",
        "sprint = current|i.sprint_id = (SELECT sp.id FROM sprints sp WHERE sp.project_id = i.project_id AND sp.status = ?)|[ACTIVE]",
        "type != bug|(NOT i.type = ?)|[BUG]",
        "label NOT IN (ui)|(NOT EXISTS (SELECT 1 FROM issue_labels l WHERE l.issue_id = i.id AND l.label = ?))|[ui]",
        "label IS EMPTY|NOT EXISTS (SELECT 1 FROM issue_labels l WHERE l.issue_id = i.id)|[]",
        "resolved IS NOT EMPTY|(NOT i.resolved_at IS NULL)|[]",
        "key = FT-12|i.issue_key = ? COLLATE NOCASE|[FT-12]",
        "key ~ FT|i.issue_key LIKE ? ESCAPE '\\'|[%FT%]",
        "points != 5|(i.story_points IS NULL OR NOT i.story_points = ?)|[5]",
        "updated < \"2026-11-01\"|substr(i.updated_at, 1, 10) < ?|[2026-11-01]",
        "type = bug AND NOT priority = low OR points = 1|((i.type = ? AND (NOT i.priority = ?)) OR i.story_points = ?)|[BUG, 2, 1]"
    })
    void translationTable(String query, String condition, String parameters) {
        assertEquals(condition, condition(query), query);
        assertEquals(parameters, params(query), query);
    }

    @Test
    void textSearchesTitleAndDescriptionAndEscapesWildcards() {
        assertEquals("(i.title LIKE ? ESCAPE '\\' OR i.description LIKE ? ESCAPE '\\')", condition("text ~ \"login\""));
        assertEquals("[%100\\%\\_done%, %100\\%\\_done%]", params("text ~ \"100%_done\""));
    }

    @Test
    void emptyQueryGivesEveryIssueNewestUpdatedFirst() {
        SqlQuery q = sql("");
        assertEquals("SELECT i.id FROM issues i WHERE i.project_id = ? ORDER BY i.updated_at DESC, i.id LIMIT 500", q.sql());
        assertEquals(List.of(1L), q.parameters());
    }

    @Test
    void orderByUsesTheColumnsOfTheEnum() {
        assertEquals("SELECT i.id FROM issues i WHERE i.project_id = ? ORDER BY i.priority DESC, i.created_at ASC, i.id LIMIT 500",
                sql("ORDER BY priority DESC, created").sql());
    }

    @Test
    void userTextNeverAppearsInTheSql() {
        String attack = "x'); DROP TABLE issues; --";
        SqlQuery q = sql("text ~ \"" + attack + "\" OR assignee = \"" + attack + "\"");
        assertFalse(q.sql().contains("DROP"));
        assertEquals(4, q.parameters().size());
    }
}
