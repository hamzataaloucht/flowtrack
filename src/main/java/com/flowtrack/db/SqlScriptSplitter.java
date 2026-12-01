package com.flowtrack.db;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/*
 * Cuts a SQL script into statements (JDBC runs one statement at a time).
 * A ';' ends a statement, except inside a '...' string ('' is an escaped quote) or a -- comment.
 * Comments are dropped. Iterator pattern: the statements are produced one by one, on demand.
 */
public final class SqlScriptSplitter implements Iterable<String> {

    private final String script;

    public SqlScriptSplitter(String script) {
        this.script = script == null ? "" : script;
    }

    public static List<String> split(String script) {
        List<String> statements = new ArrayList<>();
        for (String statement : new SqlScriptSplitter(script)) {
            statements.add(statement);
        }
        return statements;
    }

    @Override
    public Iterator<String> iterator() {
        return new StatementIterator();
    }

    private final class StatementIterator implements Iterator<String> {

        private int pos;
        private String next;

        StatementIterator() {
            next = readStatement();
        }

        @Override
        public boolean hasNext() {
            return next != null;
        }

        @Override
        public String next() {
            if (next == null) {
                throw new NoSuchElementException();
            }
            String current = next;
            next = readStatement();
            return current;
        }

        // The next non-empty statement, or null at the end of the script.
        private String readStatement() {
            StringBuilder sb = new StringBuilder();
            boolean inString = false;
            while (pos < script.length()) {
                char ch = script.charAt(pos);
                if (inString) {
                    sb.append(ch);
                    if (ch == '\'') {
                        if (pos + 1 < script.length() && script.charAt(pos + 1) == '\'') {
                            sb.append('\'');
                            pos++;
                        } else {
                            inString = false;
                        }
                    }
                    pos++;
                } else if (ch == '\'') {
                    inString = true;
                    sb.append(ch);
                    pos++;
                } else if (ch == '-' && pos + 1 < script.length() && script.charAt(pos + 1) == '-') {
                    while (pos < script.length() && script.charAt(pos) != '\n') {
                        pos++;
                    }
                } else if (ch == ';') {
                    pos++;
                    String statement = sb.toString().trim();
                    if (!statement.isEmpty()) {
                        return statement;
                    }
                    sb.setLength(0);
                } else {
                    sb.append(ch);
                    pos++;
                }
            }
            String last = sb.toString().trim();
            return last.isEmpty() ? null : last;
        }
    }
}
