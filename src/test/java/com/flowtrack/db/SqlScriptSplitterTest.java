package com.flowtrack.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

class SqlScriptSplitterTest {

    @Test
    void exampleOfTheSpecGivesTwoStatements() {
        String script = "INSERT INTO t VALUES ('a;b'); -- done;\nCREATE INDEX i ON t(x);";
        assertEquals(List.of("INSERT INTO t VALUES ('a;b')", "CREATE INDEX i ON t(x)"), SqlScriptSplitter.split(script));
    }

    @Test
    void commentsOnlyGiveNoStatement() {
        assertEquals(List.of(), SqlScriptSplitter.split("-- nothing here;\n-- still nothing\n"));
        assertEquals(List.of(), SqlScriptSplitter.split(""));
        assertEquals(List.of(), SqlScriptSplitter.split(null));
    }

    @Test
    void doubledQuoteIsAnEscapedQuote() {
        assertEquals(List.of("INSERT INTO t VALUES ('it''s; fine')", "SELECT 1"),
                SqlScriptSplitter.split("INSERT INTO t VALUES ('it''s; fine'); SELECT 1;"));
    }

    @Test
    void lastStatementWithoutSemicolonIsKept() {
        assertEquals(List.of("SELECT 1", "SELECT 2"), SqlScriptSplitter.split("SELECT 1;\nSELECT 2"));
    }

    @Test
    void emptyStatementsAreSkipped() {
        assertEquals(List.of("SELECT 1"), SqlScriptSplitter.split(";;  ;SELECT 1;;"));
    }

    @Test
    void dashesInsideAStringAreNotAComment() {
        assertEquals(List.of("SELECT '--not a comment'"), SqlScriptSplitter.split("SELECT '--not a comment';"));
    }

    @Test
    void iteratorGivesStatementsOneByOne() {
        Iterator<String> it = new SqlScriptSplitter("SELECT 1; SELECT 2;").iterator();
        assertTrue(it.hasNext());
        assertEquals("SELECT 1", it.next());
        assertEquals("SELECT 2", it.next());
        assertFalse(it.hasNext());
        assertThrows(NoSuchElementException.class, it::next);
    }
}
