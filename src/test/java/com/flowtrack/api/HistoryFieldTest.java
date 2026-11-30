package com.flowtrack.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HistoryFieldTest {

    @Test
    void dbNames_roundTrip() {
        for (HistoryField f : HistoryField.values()) {
            assertEquals(f, HistoryField.fromDbName(f.dbName()));
        }
        assertEquals("story_points", HistoryField.STORY_POINTS.dbName());
    }

    @Test
    void unknownDbName_isRefused() {
        assertThrows(IllegalArgumentException.class, () -> HistoryField.fromDbName("STATE"));
        assertThrows(IllegalArgumentException.class, () -> HistoryField.fromDbName(null));
    }

    @Test
    void historyEntry_allowsNullValues_butNotNullFieldOrTime() {
        assertDoesNotThrow(() -> new HistoryEntry(1, 7, 3, HistoryField.CREATED, null, null,
                java.time.Instant.EPOCH));
        assertThrows(NullPointerException.class, () -> new HistoryEntry(1, 7, 3, null, null, null,
                java.time.Instant.EPOCH));
    }
}
