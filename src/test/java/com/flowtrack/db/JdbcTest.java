package com.flowtrack.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdbcTest {

    private Database db;

    @BeforeEach
    void setUp() {
        db = Database.inMemory();
        db.inTransaction(c -> {
            try (Statement s = c.createStatement()) {
                return s.executeUpdate("CREATE TABLE things (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "at TEXT, day TEXT, ref INTEGER, points INTEGER, flag INTEGER)");
            }
        });
    }

    @AfterEach
    void tearDown() {
        db.close();
    }

    private long insert(Instant at, LocalDate day, Long ref, Integer points, boolean flag) {
        return db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO things (at, day, ref, points, flag) VALUES (?, ?, ?, ?, ?)")) {
                Jdbc.setInstant(ps, 1, at);
                Jdbc.setDate(ps, 2, day);
                Jdbc.setNullableLong(ps, 3, ref);
                Jdbc.setNullableInt(ps, 4, points);
                Jdbc.setBoolean(ps, 5, flag);
                ps.executeUpdate();
            }
            return Jdbc.lastInsertId(c);
        });
    }

    private <T> T read(long id, ResultSetReader<T> reader) {
        return db.withConnection(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM things WHERE id = ?")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return reader.read(rs);
                }
            }
        });
    }

    interface ResultSetReader<T> {
        T read(ResultSet rs) throws java.sql.SQLException;
    }

    @Test
    void instantsAreStoredAsUtcTextToTheSecond() {
        assertEquals("2026-11-03T14:05:00Z", Jdbc.toText(Instant.parse("2026-11-03T14:05:00.789Z")));
        assertNull(Jdbc.toText(null));
        assertNull(Jdbc.toInstant(null));
    }

    @Test
    void roundTripOfEveryKindOfValue() {
        Instant at = Instant.parse("2026-11-03T14:05:00Z");
        long id = insert(at, LocalDate.of(2026, 11, 3), 42L, 8, true);
        assertEquals(at, read(id, rs -> Jdbc.getInstant(rs, "at")));
        assertEquals(LocalDate.of(2026, 11, 3), read(id, rs -> Jdbc.getDate(rs, "day")));
        assertEquals(Long.valueOf(42), read(id, rs -> Jdbc.getNullableLong(rs, "ref")));
        assertEquals(Integer.valueOf(8), read(id, rs -> Jdbc.getNullableInt(rs, "points")));
        boolean flag = read(id, rs -> Jdbc.getBoolean(rs, "flag"));
        assertTrue(flag);
    }

    @Test
    void nullsStayNull() {
        long id = insert(null, null, null, null, false);
        assertNull(read(id, rs -> Jdbc.getInstant(rs, "at")));
        assertNull(read(id, rs -> Jdbc.getDate(rs, "day")));
        assertNull(read(id, rs -> Jdbc.getNullableLong(rs, "ref")));
        assertNull(read(id, rs -> Jdbc.getNullableInt(rs, "points")));
        boolean flag = read(id, rs -> Jdbc.getBoolean(rs, "flag"));
        assertFalse(flag);
    }

    @Test
    void zeroIsNotNull() {
        long id = insert(null, null, 0L, 0, false);
        assertEquals(Long.valueOf(0), read(id, rs -> Jdbc.getNullableLong(rs, "ref")));
        assertEquals(Integer.valueOf(0), read(id, rs -> Jdbc.getNullableInt(rs, "points")));
    }

    @Test
    void lastInsertIdGrows() {
        long first = insert(null, null, null, null, false);
        long second = insert(null, null, null, null, false);
        assertEquals(first + 1, second);
    }
}
