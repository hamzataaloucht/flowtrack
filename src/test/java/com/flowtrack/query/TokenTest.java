package com.flowtrack.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TokenTest {

    @Test
    void valuesShowTheirText() {
        assertEquals("IDENT(points)@0", new Token(TokenType.IDENT, "points", 0).toString());
        assertEquals("DURATION(-7d)@11", new Token(TokenType.DURATION, "-7d", 11).toString());
    }

    @Test
    void othersShowOnlyTheirType() {
        assertEquals("NEQ@6", new Token(TokenType.NEQ, "!=", 6).toString());
        assertEquals("EOF@9", new Token(TokenType.EOF, "", 9).toString());
    }

    @Test
    void valueTypes() {
        assertTrue(TokenType.STRING.isValue());
        assertTrue(TokenType.NUMBER.isValue());
        assertFalse(TokenType.AND.isValue());
        assertFalse(TokenType.EOF.isValue());
    }

    @Test
    void typeAndTextAreRequired() {
        assertThrows(NullPointerException.class, () -> new Token(null, "x", 0));
        assertThrows(NullPointerException.class, () -> new Token(TokenType.IDENT, null, 0));
    }
}
