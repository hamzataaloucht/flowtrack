package com.flowtrack.db;

import com.flowtrack.api.FlowTrackException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

/*
 * Gives JDBC connections to the SQLite database. Every connection has foreign keys turned on
 * (SQLite turns them off by default). Not a Singleton: AppContext creates one, tests create their own.
 */
public final class Database implements AutoCloseable {

    private final String url;
    // An in-memory database disappears when its last connection closes, so we keep one open.
    private final Connection keepAlive;

    private Database(String url, boolean keepOpen) {
        this.url = url;
        this.keepAlive = keepOpen ? open() : null;
    }

    // The real database, e.g. ~/.flowtrack/flowtrack.db. The folder is created if needed.
    public static Database file(Path path) {
        Path absolute = path.toAbsolutePath();
        try {
            if (absolute.getParent() != null) {
                Files.createDirectories(absolute.getParent());
            }
        } catch (IOException e) {
            throw new FlowTrackException("Cannot create the folder of " + absolute, e);
        }
        return new Database("jdbc:sqlite:" + absolute, false);
    }

    // A new empty database in memory, different for each call, so tests never see each other's data.
    public static Database inMemory() {
        return new Database("jdbc:sqlite:file:mem" + UUID.randomUUID() + "?mode=memory&cache=shared", true);
    }

    public String url() {
        return url;
    }

    // A new connection; the caller closes it (try-with-resources).
    public Connection connection() {
        return open();
    }

    // Runs the work in one transaction: commit if it returns, rollback if it throws.
    public <T> T inTransaction(SqlFunction<T> work) {
        try (Connection c = open()) {
            c.setAutoCommit(false);
            try {
                T result = work.apply(c);
                c.commit();
                return result;
            } catch (SQLException e) {
                c.rollback();
                throw new FlowTrackException("Database error: " + e.getMessage(), e);
            } catch (RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new FlowTrackException("Database error: " + e.getMessage(), e);
        }
    }

    // For reads: one connection in auto-commit mode.
    public <T> T withConnection(SqlFunction<T> work) {
        try (Connection c = open()) {
            return work.apply(c);
        } catch (SQLException e) {
            throw new FlowTrackException("Database error: " + e.getMessage(), e);
        }
    }

    @Override
    public void close() {
        if (keepAlive != null) {
            try {
                keepAlive.close();
            } catch (SQLException e) {
                throw new FlowTrackException("Cannot close the database", e);
            }
        }
    }

    private Connection open() {
        try {
            Connection c = DriverManager.getConnection(url);
            try (Statement s = c.createStatement()) {
                s.execute("PRAGMA foreign_keys = ON");
                s.execute("PRAGMA busy_timeout = 3000");
            }
            return c;
        } catch (SQLException e) {
            throw new FlowTrackException("Cannot open the database " + url + ": " + e.getMessage(), e);
        }
    }
}
