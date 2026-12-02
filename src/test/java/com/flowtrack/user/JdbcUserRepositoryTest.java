package com.flowtrack.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.db.Database;
import com.flowtrack.testutil.TestDb;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdbcUserRepositoryTest {

    private TestDb t;
    private Database db;
    private final JdbcUserRepository repo = new JdbcUserRepository();

    @BeforeEach
    void setUp() {
        t = TestDb.fresh();
        db = t.database();
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    private User insert(String username, String display, Role... roles) {
        return db.inTransaction(c -> repo.insert(c, username, display, "hash-" + username, Set.of(roles),
                Instant.parse("2026-12-01T10:00:00Z")));
    }

    @Test
    void insertAndFindWithRoles() {
        User amine = insert("amine", "Amine A.", Role.DEVELOPER, Role.REVIEWER);
        User read = db.withConnection(c -> repo.findById(c, amine.id())).orElseThrow();
        assertEquals(amine, read);
        assertEquals(Set.of(Role.DEVELOPER, Role.REVIEWER), read.roles());
        assertEquals("hash-amine", db.withConnection(c -> repo.passwordHash(c, amine.id())).orElseThrow());
    }

    @Test
    void usernameIgnoresCase() {
        insert("amine", "Amine", Role.DEVELOPER);
        assertTrue(db.withConnection(c -> repo.findByUsername(c, "AMINE")).isPresent());
        assertTrue(db.withConnection(c -> repo.findByUsername(c, "nobody")).isEmpty());
    }

    @Test
    void findAllSortedByDisplayName() {
        insert("yahya", "Yahya", Role.DEVELOPER);
        insert("amine", "amine", Role.DEVELOPER);
        insert("hamza", "Hamza", Role.ADMIN);
        List<String> names = db.withConnection(repo::findAll).stream().map(User::displayName).toList();
        assertEquals(List.of("amine", "Hamza", "Yahya"), names);
        assertEquals(3, (int) db.withConnection(repo::count));
    }

    @Test
    void rolesActiveAndPasswordCanChange() {
        User u = insert("sara", "Sara", Role.REPORTER);
        db.inTransaction(c -> {
            repo.updateRoles(c, u.id(), Set.of(Role.DEVELOPER));
            repo.setActive(c, u.id(), false);
            repo.updatePasswordHash(c, u.id(), "new-hash");
            return null;
        });
        User read = db.withConnection(c -> repo.findById(c, u.id())).orElseThrow();
        assertEquals(Set.of(Role.DEVELOPER), read.roles());
        assertFalse(read.active());
        assertEquals("new-hash", db.withConnection(c -> repo.passwordHash(c, u.id())).orElseThrow());
    }
}
