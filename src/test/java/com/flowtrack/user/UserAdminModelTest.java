package com.flowtrack.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import com.flowtrack.app.AppContext;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserAdminModelTest {

    private AppContext ctx;
    private UserAdminModel model;
    private User admin;

    @BeforeEach
    void setUp() {
        ctx = AppContext.inMemory(Clock.fixed(Instant.parse("2026-12-12T09:00:00Z"), ZoneOffset.UTC));
        ctx.firstStart();
        admin = ctx.users().authenticate("admin", "admin1234".toCharArray()).orElseThrow();
        ctx.session().login(admin);
        model = new UserAdminModel(ctx.users(), ctx.session());
    }

    @AfterEach
    void tearDown() {
        ctx.close();
    }

    private User user(String name) {
        return ctx.users().findByUsername(name).orElseThrow();
    }

    @Test
    void create_newAccountCanLogIn() {
        assertEquals(Optional.empty(), model.create("yahya", "Yahya", "password1".toCharArray(),
                "password1".toCharArray(), Set.of(Role.DEVELOPER)));
        assertTrue(ctx.users().authenticate("yahya", "password1".toCharArray()).isPresent());
        assertEquals(2, model.users().size());
    }

    @Test
    void create_passwordsMustMatch_andTheServiceRulesAreShown() {
        assertEquals(Optional.of("The two passwords are different"), model.create("yahya", "Yahya",
                "password1".toCharArray(), "password2".toCharArray(), Set.of(Role.DEVELOPER)));
        assertEquals(Optional.of("Username must be 3 to 20 characters: a-z, 0-9, '.' or '_'\n"
                        + "Password must have at least 8 characters"),
                model.create("Y!", "Yahya", "short".toCharArray(), "short".toCharArray(), Set.of(Role.DEVELOPER)));
        assertEquals(1, model.users().size());
    }

    @Test
    void create_wipesBothPasswords() {
        char[] pw = "password1".toCharArray();
        char[] confirm = "password1".toCharArray();
        model.create("yahya", "Yahya", pw, confirm, Set.of(Role.DEVELOPER));
        assertEquals("\0".repeat(9), new String(pw));
        assertEquals("\0".repeat(9), new String(confirm));
    }

    @Test
    void roles_canChange_butNotYourOwnAdminRole() {
        model.create("houssam", "Houssam", "password1".toCharArray(), "password1".toCharArray(), Set.of(Role.DEVELOPER));
        long houssam = user("houssam").id();
        assertEquals(Optional.empty(), model.setRoles(houssam, Set.of(Role.DEVELOPER, Role.REVIEWER)));
        assertEquals(Set.of(Role.DEVELOPER, Role.REVIEWER), user("houssam").roles());
        assertEquals(Optional.of("A user needs at least one role"), model.setRoles(houssam, Set.of()));
        assertEquals(Optional.of("You cannot remove your own Admin role"), model.setRoles(admin.id(), Set.of(Role.DEVELOPER)));
        assertTrue(user("admin").roles().contains(Role.ADMIN));
    }

    @Test
    void deactivate_someoneElse_butNotYourself() {
        model.create("sara", "Sara", "password1".toCharArray(), "password1".toCharArray(), Set.of(Role.REPORTER));
        long sara = user("sara").id();
        assertEquals(Optional.empty(), model.setActive(sara, false));
        assertFalse(user("sara").active());
        assertTrue(ctx.users().authenticate("sara", "password1".toCharArray()).isEmpty());
        assertEquals(Optional.empty(), model.setActive(sara, true));
        assertTrue(ctx.users().authenticate("sara", "password1".toCharArray()).isPresent());
        assertEquals(Optional.of("You cannot deactivate your own account"), model.setActive(admin.id(), false));
    }

    @Test
    void aNonAdminCannotManageUsers() {
        model.create("sara", "Sara", "password1".toCharArray(), "password1".toCharArray(), Set.of(Role.REPORTER));
        ctx.session().login(user("sara"));
        Optional<String> refused = model.create("omar", "Omar", "password1".toCharArray(), "password1".toCharArray(),
                Set.of(Role.REPORTER));
        assertTrue(refused.isPresent());
        assertTrue(model.setActive(admin.id(), false).isPresent());
    }

    @Test
    void changeMyPassword() {
        assertEquals(Optional.of("The two new passwords are different"),
                model.changeMyPassword("admin1234".toCharArray(), "newpass12".toCharArray(), "newpass13".toCharArray()));
        assertEquals(Optional.of("The current password is wrong"),
                model.changeMyPassword("wrong".toCharArray(), "newpass12".toCharArray(), "newpass12".toCharArray()));
        assertEquals(Optional.empty(),
                model.changeMyPassword("admin1234".toCharArray(), "newpass12".toCharArray(), "newpass12".toCharArray()));
        assertTrue(ctx.users().authenticate("admin", "newpass12".toCharArray()).isPresent());
        assertTrue(ctx.users().authenticate("admin", "admin1234".toCharArray()).isEmpty());
    }

    @Test
    void describe_showsRolesAndState() {
        assertEquals("Administrator (admin) · Admin", UserAdminModel.describe(admin));
        User off = new User(9, "sara", "Sara", Set.of(Role.REVIEWER, Role.REPORTER), false);
        assertEquals("Sara (sara) · Reporter, Reviewer · inactive", UserAdminModel.describe(off));
    }
}
