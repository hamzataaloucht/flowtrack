package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QueryErrorTest {

    @Test
    void keepsMessageAndPosition() {
        QueryError e = new QueryError("Unknown field 'foo'", 0);
        assertEquals("Unknown field 'foo'", e.message());
        assertEquals(0, e.position());
    }

    @Test
    void positionZeroIsValid_minusOneIsNot() {
        assertDoesNotThrow(() -> new QueryError("x", 0));
        assertThrows(IllegalArgumentException.class, () -> new QueryError("x", -1));
    }

    @Test
    void messageIsRequired() {
        assertThrows(NullPointerException.class, () -> new QueryError(null, 3));
        assertThrows(IllegalArgumentException.class, () -> new QueryError("  ", 3));
    }

    @Test
    void syntaxException_isAFlowTrackException() {
        assertInstanceOf(FlowTrackException.class, new QuerySyntaxException("x", 0));
    }

    @Test
    void syntaxException_carriesTheError() {
        QuerySyntaxException ex = new QuerySyntaxException("Expected ')'", 11);
        assertEquals(new QueryError("Expected ')'", 11), ex.error());
        assertEquals("Expected ')' (at position 11)", ex.getMessage());
    }
}
