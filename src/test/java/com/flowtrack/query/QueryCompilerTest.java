package com.flowtrack.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.QueryError;
import com.flowtrack.api.QuerySyntaxException;
import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QueryCompilerTest {

    private final QueryCompiler compiler = new QueryCompiler();
    private final QueryContext ctx = new QueryContext(7, new User(3, "amine", "Amine", Set.of(Role.DEVELOPER), true),
            LocalDate.of(2026, 12, 1));

    @Test
    void compileValidText() {
        SqlQuery q = compiler.compile("type = bug AND assignee = me", ctx);
        assertEquals(List.of(7L, "BUG", 3L), q.parameters());
        assertTrue(q.sql().contains("(i.type = ? AND i.assignee_id = ?)"));
    }

    @Test
    void compileStopsAtEveryKindOfError() {
        assertEquals(9, assertThrows(QuerySyntaxException.class, () -> compiler.compile("status = @", ctx)).error().position());
        assertEquals(11, assertThrows(QuerySyntaxException.class, () -> compiler.compile("(type = bug", ctx)).error().position());
        assertEquals(0, assertThrows(QuerySyntaxException.class, () -> compiler.compile("type > bug", ctx)).error().position());
    }

    @Test
    void checkGivesTheErrorOrNothing() {
        assertEquals(Optional.empty(), compiler.check("priority >= high"));
        assertEquals(Optional.of(new QueryError("Unknown field 'foo'", 0)), compiler.check("foo = 1"));
        assertEquals(Optional.of(new QueryError("Unterminated string", 8)), compiler.check("title = \"abc"));
    }
}
