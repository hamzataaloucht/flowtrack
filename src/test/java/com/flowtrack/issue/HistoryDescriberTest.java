package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.flowtrack.api.HistoryEntry;
import com.flowtrack.api.HistoryField;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HistoryDescriberTest {

    private static final Map<Long, String> USERS = Map.of(3L, "Amine", 4L, "Yahya");
    private static final Map<Long, String> STATES = Map.of(1L, "To Do", 2L, "In Progress", 3L, "In Review");

    private final HistoryDescriber describer = new HistoryDescriber(new HistoryDescriber.Names() {
        public String user(long id) { return USERS.get(id); }
        public String state(long id) { return STATES.get(id); }
        public String sprint(long id) { return "Sprint " + id; }
        public String component(long id) { return "Backend"; }
    });

    private String say(HistoryField field, String oldValue, String newValue) {
        HistoryEntry e = new HistoryEntry(1, 7, 3, field, oldValue, newValue, Instant.parse("2026-12-01T10:00:00Z"));
        return describer.describe(e, "FT-7");
    }

    @Test
    void sentenceForEveryField() {
        assertEquals("Amine created FT-7", say(HistoryField.CREATED, null, null));
        assertEquals("Amine moved FT-7 from In Progress to In Review", say(HistoryField.STATE, "2", "3"));
        assertEquals("Amine assigned FT-7 to Yahya", say(HistoryField.ASSIGNEE, null, "4"));
        assertEquals("Amine unassigned FT-7", say(HistoryField.ASSIGNEE, "4", null));
        assertEquals("Amine added FT-7 to Sprint 2", say(HistoryField.SPRINT, null, "2"));
        assertEquals("Amine moved FT-7 to the backlog", say(HistoryField.SPRINT, "2", null));
        assertEquals("Amine changed the priority of FT-7 from Medium to High", say(HistoryField.PRIORITY, "3", "4"));
        assertEquals("Amine changed the type of FT-7 from Bug to Story", say(HistoryField.TYPE, "BUG", "STORY"));
        assertEquals("Amine set the story points of FT-7 to 5", say(HistoryField.STORY_POINTS, null, "5"));
        assertEquals("Amine removed the story points of FT-7", say(HistoryField.STORY_POINTS, "5", null));
        assertEquals("Amine changed the labels of FT-7 to backend, ui", say(HistoryField.LABELS, null, "backend,ui"));
        assertEquals("Amine removed the labels of FT-7", say(HistoryField.LABELS, "ui", null));
        assertEquals("Amine renamed FT-7 to \"Login fails\"", say(HistoryField.TITLE, "Login", "Login fails"));
        assertEquals("Amine edited the description of FT-7", say(HistoryField.DESCRIPTION, "", "Steps"));
        assertEquals("Amine moved FT-7 to component Backend", say(HistoryField.COMPONENT, null, "9"));
        assertEquals("Amine removed the component of FT-7", say(HistoryField.COMPONENT, "9", null));
    }
}
