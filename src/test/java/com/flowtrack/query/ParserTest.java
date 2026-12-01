package com.flowtrack.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.flowtrack.api.QuerySyntaxException;
import com.flowtrack.query.ast.ComparisonExpr;
import com.flowtrack.query.ast.ExprPrinter;
import com.flowtrack.query.ast.ValueKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ParserTest {

    private static String tree(String query) {
        return ExprPrinter.print(Parser.parse(query));
    }

    // The parser table of the specification, plus a few more shapes.
    @ParameterizedTest
    @CsvSource(delimiterString = "|", value = {
        "type = bug OR priority = high AND points > 3|Query(Or(type=bug, And(priority=high, points>3)), [])",
        "(type = bug OR type = task) AND assignee IS EMPTY|Query(And(Or(type=bug, type=task), Empty(assignee)), [])",
        "label NOT IN (ui, backend)|Query(NotIn(label, [ui, backend]), [])",
        "ORDER BY priority DESC, created|Query(null, [priority DESC, created ASC])",
        "assignee = me ORDER BY points asc|Query(assignee=me, [points ASC])",
        "NOT type = bug AND NOT NOT sprint IS NOT EMPTY|Query(And(Not(type=bug), Not(Not(NotEmpty(sprint)))), [])",
        "((((type = bug))))|Query(type=bug, [])",
        "label IN (ui)|Query(In(label, [ui]), [])",
        "text ~ \"login page\"|Query(text~login page, [])",
        "key ~ FT-12|Query(key~FT-12, [])",
        "|Query(null, [])"
    })
    void shapes(String query, String expected) {
        assertEquals(expected, tree(query == null ? "" : query));
    }

    @Test
    void orIsLeftAssociative() {
        assertEquals("Query(Or(Or(type=bug, type=task), type=story), [])", tree("type = bug OR type = task OR type = story"));
    }

    @Test
    void valuesKeepTheirKindAndPosition() {
        ComparisonExpr c = (ComparisonExpr) Parser.parse("created >= -7d").where();
        assertEquals(ValueKind.DURATION, c.value().kind());
        assertEquals(11, c.value().position());
        assertEquals(0, c.position());
    }

    private static void assertError(String query, String message, int position) {
        QuerySyntaxException e = assertThrows(QuerySyntaxException.class, () -> Parser.parse(query));
        assertEquals(message, e.error().message(), query);
        assertEquals(position, e.error().position(), query);
    }

    @Test
    void errorsOfTheSpecification() {
        assertError("status = ", "Expected a value after '='", 9);
        assertError("(type = bug", "Expected ')'", 11);
        assertError("foo = 1", "Unknown field 'foo'", 0);
        assertError("type bug", "Expected an operator after 'type'", 5);
    }

    @Test
    void moreErrors() {
        assertError("type = bug AND", "Expected a field name", 14);
        assertError("label IN ui", "Expected '(' after IN", 9);
        assertError("label IN (ui,)", "Expected a value after ','", 13);
        assertError("label NOT ui", "Expected IN after NOT", 10);
        assertError("assignee IS NULL", "Expected EMPTY after IS", 12);
        assertError("text ~ 3", "Expected a text after '~'", 7);
        assertError("ORDER priority", "Expected BY after ORDER", 6);
        assertError("ORDER BY size", "Unknown field 'size'", 9);
        assertError("type = bug)", "Unexpected ')'", 10);
        assertError("type = bug type = task", "Unexpected 'type'", 11);
    }
}
