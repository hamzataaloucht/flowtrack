package com.flowtrack.user;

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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class UserServiceImplTest {

    private TestDb t;
    private UserServiceImpl service;
    private User admin;

    @BeforeEach
    void setUp() {
        t = TestDb.fresh();
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        service = new UserServiceImpl(t.database(), new JdbcUserRepository(), new PasswordHasher(1000), clock);
        admin = new User(t.user("admin", Role.ADMIN), "admin", "Admin", Set.of(Role.ADMIN), true);
    }

    @AfterEach
    void tearDown() {
        t.close();
    }

    private User amine() {
        return service.create("Amine", "Amine A.", "secret123".toCharArray(), Set.of(Role.DEVELOPER), admin);
    }

    @Test
    void createThenAuthenticate() {
        User amine = amine();
        assertEquals("amine", amine.username());
        assertEquals(amine, service.authenticate("amine", "secret123".toCharArray()).orElseThrow());
        assertEquals(amine, service.authenticate("AMINE", "secret123".toCharArray()).orElseThrow());
    }

    @Test
    void wrongPasswordInactiveOrUnknownGiveNothing() {
        User amine = amine();
        assertTrue(service.authenticate("amine", "wrong-pass".toCharArray()).isEmpty());
        assertTrue(service.authenticate("nobody", "secret123".toCharArray()).isEmpty());
        service.setActive(amine.id(), false, admin);
        assertTrue(service.authenticate("amine", "secret123".toCharArray()).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"ab, false", "abc, true", "a.b_c9, true", "abcdefghijklmnopqrst, true", "abcdefghijklmnopqrstu, false", "'a b c', false"})
    void usernameRules(String username, boolean valid) {
        if (valid) {
            service.create(username, "Someone", "secret123".toCharArray(), Set.of(Role.REPORTER), admin);
        } else {
            ValidationException e = assertThrows(ValidationException.class,
                    () -> service.create(username, "Someone", "secret123".toCharArray(), Set.of(Role.REPORTER), admin));
            assertEquals(List.of("Username must be 3 to 20 characters: a-z, 0-9, '.' or '_'"), e.errors());
        }
    }

    @Test
    void everyProblemIsReportedAndDuplicatesRefused() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.create("x", "", "short".toCharArray(), Set.of(), admin));
        assertEquals(4, e.errors().size());
        amine();
        ValidationException dup = assertThrows(ValidationException.class,
                () -> service.create("amine", "Other", "secret123".toCharArray(), Set.of(Role.REPORTER), admin));
        assertEquals(List.of("Username 'amine' is already used"), dup.errors());
    }

    @Test
    void onlyAnAdminManagesUsers() {
        User amine = amine();
        assertThrows(PermissionDeniedException.class,
                () -> service.create("sara", "Sara", "secret123".toCharArray(), Set.of(Role.REPORTER), amine));
        assertThrows(PermissionDeniedException.class, () -> service.updateRoles(amine.id(), Set.of(Role.ADMIN), amine));
    }

    @Test
    void rolesChangeAndAdminCannotDeactivateHimself() {
        User amine = amine();
        assertEquals(Set.of(Role.REVIEWER), service.updateRoles(amine.id(), Set.of(Role.REVIEWER), admin).roles());
        assertThrows(ValidationException.class, () -> service.setActive(admin.id(), false, admin));
    }

    @Test
    void changePasswordNeedsTheOldOne() {
        User amine = amine();
        assertThrows(ValidationException.class,
                () -> service.changePassword(amine.id(), "wrong-pass".toCharArray(), "newsecret1".toCharArray()));
        service.changePassword(amine.id(), "secret123".toCharArray(), "newsecret1".toCharArray());
        assertTrue(service.authenticate("amine", "newsecret1".toCharArray()).isPresent());
    }

    @Test
    void passwordArraysAreWipedAfterUse() {
        char[] pw = "secret123".toCharArray();
        service.create("sara", "Sara", pw, Set.of(Role.REPORTER), admin);
        assertEquals("\0".repeat(9), new String(pw));
    }

    @Test
    void findAllSortedByDisplayName() {
        amine();
        assertEquals(List.of("Admin", "Amine A."), service.findAll().stream().map(User::displayName).toList());
    }
}
