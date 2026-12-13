package com.flowtrack.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/*
 * Brings the schema up to date: runs, in order, the migrations that never ran on this database.
 * The table schema_version remembers what ran, with a checksum of each script.
 */
public final class MigrationRunner {

    private static final String FOLDER = "/db/migration/";

    private final Database db;
    private final List<Migration> migrations;
    private final Clock clock;

    // The real migrations of src/main/resources/db/migration, listed in index.txt.
    public MigrationRunner(Database db) {
        this(db, fromClasspath(), Clock.systemUTC());
    }

    public MigrationRunner(Database db, List<Migration> migrations, Clock clock) {
        this.db = db;
        this.migrations = new ArrayList<>(migrations);
        this.migrations.sort(Comparator.comparingInt(Migration::version));
        this.clock = clock;
    }

    // Returns how many migrations ran (0 when the schema is already up to date).
    public int migrate() {
        checkConsecutive();
        createVersionTable();
        Map<Integer, String> applied = appliedChecksums();
        for (Migration m : migrations) {
            String checksum = applied.get(m.version());
            if (checksum != null && !checksum.equals(m.checksum())) {
                throw new MigrationException(oldDatabaseMessage(m));
            }
        }
        int count = 0;
        for (Migration m : migrations) {
            if (!applied.containsKey(m.version())) {
                apply(m);
                count++;
            }
        }
        return count;
    }

    // 0 for an empty database.
    public int currentVersion() {
        createVersionTable();
        return db.withConnection(c -> {
            try (Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery("SELECT COALESCE(MAX(version), 0) FROM schema_version")) {
                rs.next();
                return rs.getInt(1);
            }
        });
    }

    private void checkConsecutive() {
        for (int i = 0; i < migrations.size(); i++) {
            int expected = i + 1;
            if (migrations.get(i).version() != expected) {
                throw new MigrationException(String.format(
                        "Migration versions must be consecutive: missing V%03d", expected));
            }
        }
    }

    private void createVersionTable() {
        db.inTransaction(c -> {
            try (Statement s = c.createStatement()) {
                return s.executeUpdate("CREATE TABLE IF NOT EXISTS schema_version ("
                        + "version INTEGER PRIMARY KEY, description TEXT NOT NULL, "
                        + "checksum TEXT NOT NULL, applied_at TEXT NOT NULL)");
            }
        });
    }

    private Map<Integer, String> appliedChecksums() {
        return db.withConnection(c -> {
            Map<Integer, String> result = new HashMap<>();
            try (Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery("SELECT version, checksum FROM schema_version")) {
                while (rs.next()) {
                    result.put(rs.getInt("version"), rs.getString("checksum"));
                }
            }
            return result;
        });
    }

    // One transaction per migration: if statement 3 fails, statements 1 and 2 are rolled back too.
    private void apply(Migration m) {
        db.inTransaction(c -> {
            int number = 0;
            for (String statement : new SqlScriptSplitter(m.script())) {
                number++;
                try (Statement s = c.createStatement()) {
                    s.execute(statement);
                } catch (SQLException e) {
                    throw new MigrationException(m.name() + " failed at statement " + number + ": " + e.getMessage(), e);
                }
            }
            recordApplied(c, m, clock.instant());
            return null;
        });
    }

    // The database was made by another version of FlowTrack: say what to do instead of a technical error.
    String oldDatabaseMessage(Migration m) {
        String url = db.url();
        String file = url.startsWith("jdbc:sqlite:") ? url.substring("jdbc:sqlite:".length()) : url;
        return "This database was created by an older version of FlowTrack (" + m.name()
                + " was modified after being applied). Rename or delete " + file
                + " and start FlowTrack again to get a new database.";
    }

    private static void recordApplied(Connection c, Migration m, Instant now) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO schema_version (version, description, checksum, applied_at) VALUES (?, ?, ?, ?)")) {
            ps.setInt(1, m.version());
            ps.setString(2, m.description());
            ps.setString(3, m.checksum());
            Jdbc.setInstant(ps, 4, now);
            ps.executeUpdate();
        }
    }

    // Listing a folder inside a JAR is not reliable, so index.txt names the files in order.
    static List<Migration> fromClasspath() {
        List<Migration> result = new ArrayList<>();
        for (String line : read(FOLDER + "index.txt").split("\\R")) {
            String name = line.trim();
            if (!name.isEmpty() && !name.startsWith("#")) {
                result.add(Migration.fromFile(name, read(FOLDER + name)));
            }
        }
        return result;
    }

    private static String read(String resource) {
        try (InputStream in = MigrationRunner.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new MigrationException("Missing resource " + resource);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new MigrationException("Cannot read " + resource, e);
        }
    }
}
