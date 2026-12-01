package com.flowtrack.query;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.flowtrack.api.QuerySyntaxException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class QueryValidatorTest {

    private static void validate(String text) {
        new QueryValidator().validate(Parser.parse(text));
    }

    // Rules Q1 to Q6 of the specification, with the exact message and position.
    @ParameterizedTest
    @CsvSource(delimiterString = "|", quoteCharacter = '`', value = {
        "type > bug|Operator '>' cannot be used with field 'type'|0",
        "priority >= urgent|Unknown priority 'urgent' (use lowest, low, medium, high, highest)|12",
        "type = me|'me' can only be used with assignee or reporter|7",
        "points > many|Field 'points' needs a number|9",
        "created > \"yesterday\"|Invalid date 'yesterday' (use YYYY-MM-DD or -7d)|10",
        "type IS EMPTY|Field 'type' is never empty|0",
        "ORDER BY text|Cannot sort by 'text'|9",
        "type = epic|Unknown type 'epic' (use bug, story, task)|7",
        "label = current|'current' can only be used with sprint|8",
        "text = login|Operator '=' cannot be used with field 'text'|0",
        "status ~ open|Operator '~' cannot be used with field 'status'|0",
        "sprint IN (a, b)|Operator 'IN' cannot be used with field 'sprint'|0",
        "type = bug AND priority IN (high, urgent)|Unknown priority 'urgent' (use lowest, low, medium, high, highest)|34",
        "NOT (points < 3 OR points > x)|Field 'points' needs a number|28"
    })
    void errors(String query, String message, int position) {
        QuerySyntaxException e = assertThrows(QuerySyntaxException.class, () -> validate(query));
        assertEquals(message, e.error().message(), query);
        assertEquals(position, e.error().position(), query);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", "type = bug", "priority >= High", "assignee = me", "reporter = amine", "assignee IS EMPTY",
        "label NOT IN (ui, backend)", "sprint = current", "points <= 5", "created >= -7d",
        "resolved < \"2026-11-30\"", "text ~ \"login page\"", "key = FT-12", "key ~ FT",
        "status = \"In Review\" ORDER BY priority DESC, created", "resolved IS NOT EMPTY"
    })
    void validQueriesPass(String query) {
        assertDoesNotThrow(() -> validate(query));
    }
}
