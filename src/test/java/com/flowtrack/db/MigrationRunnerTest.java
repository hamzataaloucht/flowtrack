package com.flowtrack.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.ResultSet;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MigrationRunnerTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC);
    private static final Migration V1 = new Migration(1, "create notes", "CREATE TABLE notes (id INTEGER PRIMARY KEY, text TEXT);");
    private static final Migration V2 = new Migration(2, "add tags", "CREATE TABLE tags (id INTEGER PRIMARY KEY);"
            + "INSERT INTO notes (text) VALUES ('first; note');");

    private final Database db = Database.inMemory();

    @AfterEach
    void close() {
        db.close();
    }

    private MigrationRunner runner(Migration... migrations) {
        return new MigrationRunner(db, List.of(migrations), CLOCK);
    }

    private boolean tableExists(String name) {
        return db.withConnection(c -> {
            try (ResultSet rs = c.getMetaData().getTables(null, null, name, null)) {
                return rs.next();
            }
        });
    }

    @Test
    void freshDatabase_appliesEveryMigration() {
        assertEquals(2, runner(V1, V2).migrate());
        assertEquals(2, runner(V1, V2).currentVersion());
        assertTrue(tableExists("notes"));
        assertTrue(tableExists("tags"));
    }

    @Test
    void secondRun_appliesNothing() {
        runner(V1, V2).migrate();
        assertEquals(0, runner(V1, V2).migrate());
    }

    @Test
    void onlyNewMigrationsRun() {
        assertEquals(1, runner(V1).migrate());
        assertEquals(1, runner(V1, V2).migrate());
        assertEquals(2, runner(V1, V2).currentVersion());
    }

    @Test
    void emptyDatabaseIsVersionZero() {
        assertEquals(0, runner().currentVersion());
    }

    @Test
    void editedScript_isRefused() {
        runner(V1).migrate();
        Migration edited = new Migration(1, "create notes", "CREATE TABLE notes (id INTEGER PRIMARY KEY, body TEXT);");
        MigrationException e = assertThrows(MigrationException.class, () -> runner(edited).migrate());
        assertTrue(e.getMessage().startsWith("This database was created by an older version of FlowTrack"
                + " (V001 was modified after being applied). Rename or delete "));
        assertTrue(e.getMessage().endsWith(" and start FlowTrack again to get a new database."));
    }

    @Test
    void failingMigration_isRolledBackAndKeepsTheOlderOnes() {
        Migration broken = new Migration(2, "broken", "CREATE TABLE tags (id INTEGER PRIMARY KEY);"
                + "INSERT INTO nowhere VALUES (1);");
        MigrationException e = assertThrows(MigrationException.class, () -> runner(V1, broken).migrate());
        assertTrue(e.getMessage().startsWith("V002 failed at statement 2: "), e.getMessage());
        assertEquals(1, runner(V1).currentVersion());
        assertTrue(tableExists("notes"));
        assertFalse(tableExists("tags"));
    }

    @Test
    void gapInVersions_isRefused() {
        Migration v3 = new Migration(3, "later", "SELECT 1;");
        MigrationException e = assertThrows(MigrationException.class, () -> runner(V1, v3).migrate());
        assertEquals("Migration versions must be consecutive: missing V002", e.getMessage());
    }

    @Test
    void fileNameGivesVersionAndDescription() {
        Migration m = Migration.fromFile("V012__add_saved_filters.sql", "SELECT 1;");
        assertEquals(12, m.version());
        assertEquals("add saved filters", m.description());
        assertEquals("V012", m.name());
        assertThrows(MigrationException.class, () -> Migration.fromFile("init.sql", ""));
    }

    @Test
    void checksumChangesWithTheScript() {
        assertEquals(64, V1.checksum().length());
        assertEquals(V1.checksum(), new Migration(1, "x", V1.script()).checksum());
        assertFalse(V1.checksum().equals(V2.checksum()));
    }

    @Test
    void oldDatabaseFile_messageNamesTheFile() throws java.io.IOException {
        java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("flowtrack");
        Database file = Database.file(dir.resolve("old.db"));
        new MigrationRunner(file, java.util.List.of(V1), java.time.Clock.systemUTC()).migrate();
        Migration edited = new Migration(1, "create notes", "CREATE TABLE notes (id INTEGER PRIMARY KEY, body TEXT);");
        MigrationException e = assertThrows(MigrationException.class,
                () -> new MigrationRunner(file, java.util.List.of(edited), java.time.Clock.systemUTC()).migrate());
        assertTrue(e.getMessage().contains("Rename or delete " + dir.resolve("old.db")));
        file.close();
    }
}
