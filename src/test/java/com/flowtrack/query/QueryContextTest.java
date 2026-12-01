package com.flowtrack.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QueryContextTest {

    private final User amine = new User(3, "amine", "Amine", Set.of(Role.DEVELOPER), true);

    @Test
    void contextNeedsAUserAndADay() {
        QueryContext ctx = new QueryContext(1, amine, LocalDate.of(2026, 12, 1));
        assertEquals(1, ctx.projectId());
        assertThrows(NullPointerException.class, () -> new QueryContext(1, null, LocalDate.of(2026, 12, 1)));
        assertThrows(NullPointerException.class, () -> new QueryContext(1, amine, null));
    }

    @Test
    void sqlQueryKeepsParametersInOrderAndCannotBeChanged() {
        List<Object> params = new ArrayList<>(List.of(1L, "BUG", 4));
        SqlQuery q = new SqlQuery("SELECT 1", params);
        params.add("later");
        assertEquals(List.of(1L, "BUG", 4), q.parameters());
        assertThrows(UnsupportedOperationException.class, () -> q.parameters().add("x"));
    }
}
