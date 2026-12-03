package com.flowtrack.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.PermissionDeniedException;
import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.api.ValidationException;
import com.flowtrack.testutil.TestDb;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SavedFilterServiceTest {

    private TestDb t;
    private SavedFilterService service;
    private User hamza;
    private User amine;
    private long ft;
    private long other;

    @BeforeEach
    void setUp() {
        t = TestDb.fresh();
        hamza = new User(t.user("hamza", Role.DEVELOPER), "hamza", "Hamza", Set.of(Role.DEVELOPER), true);
        amine = new User(t.user("amine", Role.DEVELOPER), "amine", "Amine", Set.of(Role.DEVELOPER), true);
        long wf = t.workflow("Scrum", "To Do", "Done");
        ft = t.project("FT", wf, hamza.id());
        other = t.project("OT", wf, hamza.id());
        Clock clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);
        service = new SavedFilterService(t.database(), new JdbcSavedFilterRepository(), new QueryCompiler(), clock);
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    private List<String> names(User u, long project) {
        return service.visibleTo(u, project).stream().map(SavedFilter::name).toList();
    }

    @Test
    void ownAndSharedFiltersAreVisible() {
        service.save("My bugs", "type = bug AND assignee = me", ft, false, hamza);
        service.save("Blockers", "priority = highest", null, true, hamza);
        service.save("Mine on OT", "type = task", other, false, hamza);
        assertEquals(List.of("Blockers", "My bugs"), names(hamza, ft));
        assertEquals(List.of("Blockers"), names(amine, ft));
    }

    @Test
    void invalidQueryOrNameIsRefused() {
        ValidationException e = assertThrows(ValidationException.class, () -> service.save("", "type > bug", ft, false, hamza));
        assertEquals(List.of("Filter name is required", "The query is not valid: Operator '>' cannot be used with field 'type'"),
                e.errors());
        service.save("Bugs", "type = bug", ft, false, hamza);
        assertThrows(ValidationException.class, () -> service.save("bugs", "type = bug", ft, false, hamza));
        service.save("Bugs", "type = bug", ft, false, amine);
    }

    @Test
    void onlyTheOwnerChangesOrDeletes() {
        SavedFilter f = service.save("Blockers", "priority = highest", null, true, hamza);
        assertThrows(PermissionDeniedException.class, () -> service.delete(f.id(), amine));
        SavedFilter renamed = service.update(new SavedFilter(f.id(), 0, null, "Top", "priority >= high", true, null), hamza);
        assertEquals("Top", renamed.name());
        assertEquals(hamza.id(), renamed.ownerId());
        service.delete(f.id(), hamza);
        assertTrue(names(hamza, ft).isEmpty());
    }
}
