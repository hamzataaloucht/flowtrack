package com.flowtrack.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/*
 * Small helpers so every repository stores values the same way:
 * times as ISO-8601 text in UTC to the second ("2026-11-03T14:05:00Z"), dates as "2026-11-03",
 * booleans as 0/1, and null stays null.
 */
public final class Jdbc {

    private Jdbc() {
    }

    public static String toText(Instant instant) {
        return instant == null ? null : instant.truncatedTo(ChronoUnit.SECONDS).toString();
    }

    public static Instant toInstant(String text) {
        return text == null ? null : Instant.parse(text);
    }

    public static void setInstant(PreparedStatement ps, int index, Instant value) throws SQLException {
        ps.setString(index, toText(value));
    }

    public static Instant getInstant(ResultSet rs, String column) throws SQLException {
        return toInstant(rs.getString(column));
    }

    public static void setDate(PreparedStatement ps, int index, LocalDate value) throws SQLException {
        ps.setString(index, value == null ? null : value.toString());
    }

    public static LocalDate getDate(ResultSet rs, String column) throws SQLException {
        String text = rs.getString(column);
        return text == null ? null : LocalDate.parse(text);
    }

    public static void setNullableLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setLong(index, value);
        }
    }

    // rs.getLong gives 0 for NULL, so we ask wasNull().
    public static Long getNullableLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    public static void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }

    public static Integer getNullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    public static void setBoolean(PreparedStatement ps, int index, boolean value) throws SQLException {
        ps.setInt(index, value ? 1 : 0);
    }

    public static boolean getBoolean(ResultSet rs, String column) throws SQLException {
        return rs.getInt(column) != 0;
    }

    // Id of the row just inserted with this connection.
    public static long lastInsertId(Connection c) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT last_insert_rowid()")) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
