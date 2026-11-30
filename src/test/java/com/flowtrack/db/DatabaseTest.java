package com.flowtrack.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.FlowTrackException;
import java.sql.ResultSet;
import java.sql.Statement;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DatabaseTest {

    private Database db;

    @BeforeEach
    void createTable() {
        db = Database.inMemory();
        db.inTransaction(c -> {
            try (Statement s = c.createStatement()) {
                s.execute("CREATE TABLE parents (id INTEGER PRIMARY KEY)");
                s.execute("CREATE TABLE children (id INTEGER PRIMARY KEY, parent_id INTEGER NOT NULL REFERENCES parents(id))");
            }
            return null;
        });
    }

    @AfterEach
    void close() {
        db.close();
    }

    private int count(Database database, String table) {
        return database.withConnection(c -> {
            try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM " + table)) {
                rs.next();
                return rs.getInt(1);
            }
        });
    }

    @Test
    void inTransaction_commitsWhenTheWorkReturns() {
        int inserted = db.inTransaction(c -> {
            try (Statement s = c.createStatement()) {
                return s.executeUpdate("INSERT INTO parents (id) VALUES (1)");
            }
        });
        assertEquals(1, inserted);
        assertEquals(1, count(db, "parents"));
    }

    @Test
    void inTransaction_rollsBackWhenTheWorkThrows() {
        assertThrows(IllegalStateException.class, () -> db.inTransaction(c -> {
            try (Statement s = c.createStatement()) {
                s.executeUpdate("INSERT INTO parents (id) VALUES (1)");
            }
            throw new IllegalStateException("boom");
        }));
        assertEquals(0, count(db, "parents"));
    }

    @Test
    void sqlErrorsAreWrappedAndRolledBack() {
        FlowTrackException e = assertThrows(FlowTrackException.class, () -> db.inTransaction(c -> {
            try (Statement s = c.createStatement()) {
                s.executeUpdate("INSERT INTO parents (id) VALUES (1)");
                return s.executeUpdate("INSERT INTO no_such_table VALUES (1)");
            }
        }));
        assertTrue(e.getMessage().startsWith("Database error"));
        assertEquals(0, count(db, "parents"));
    }

    @Test
    void foreignKeysAreEnforced() {
        assertThrows(FlowTrackException.class, () -> db.inTransaction(c -> {
            try (Statement s = c.createStatement()) {
                return s.executeUpdate("INSERT INTO children (id, parent_id) VALUES (1, 42)");
            }
        }));
    }

    @Test
    void twoInMemoryDatabasesAreIndependent() {
        try (Database other = Database.inMemory()) {
            other.inTransaction(c -> {
                try (Statement s = c.createStatement()) {
                    s.execute("CREATE TABLE parents (id INTEGER PRIMARY KEY)");
                    return s.executeUpdate("INSERT INTO parents (id) VALUES (7)");
                }
            });
            assertEquals(1, count(other, "parents"));
            assertEquals(0, count(db, "parents"));
        }
    }

    @Test
    void dataSurvivesBetweenConnections() {
        db.inTransaction(c -> {
            try (Statement s = c.createStatement()) {
                return s.executeUpdate("INSERT INTO parents (id) VALUES (5)");
            }
        });
        assertEquals(1, count(db, "parents"));
        assertEquals(1, count(db, "parents"));
    }
}
