package com.flowtrack.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Role;
import com.flowtrack.api.User;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProjectFormModelTest {

    private AppContext ctx;
    private ProjectFormModel form;
    private User admin;

    @BeforeEach
    void setUp() {
        ctx = AppContext.inMemory(Clock.fixed(Instant.parse("2026-12-12T09:00:00Z"), ZoneOffset.UTC));
        ctx.firstStart();
        admin = ctx.users().authenticate("admin", "admin1234".toCharArray()).orElseThrow();
        form = new ProjectFormModel(ctx.projects());
    }

    @AfterEach
    void tearDown() {
        ctx.close();
    }

    @Test
    void suggestKey_fromTheName() {
        assertEquals("MA", ProjectFormModel.suggestKey("Mobile App"));
        assertEquals("FLO", ProjectFormModel.suggestKey("FlowTrack"));
        assertEquals("ETE", ProjectFormModel.suggestKey("Été"));
        assertEquals("ABCDE", ProjectFormModel.suggestKey("a b c d e f g"));
        assertEquals("WS", ProjectFormModel.suggestKey("web 2.0 site"));
        assertEquals("XX", ProjectFormModel.suggestKey("x"));
        assertEquals("", ProjectFormModel.suggestKey("  2027 "));
        assertEquals("", ProjectFormModel.suggestKey(null));
    }

    @Test
    void create_givesTheProject() {
        assertEquals(Optional.empty(), form.create(" Mobile App ", "MA", "", ctx.workflows().defaultWorkflowId(), admin));
        assertEquals("Mobile App", form.created().orElseThrow().name());
        assertEquals(1, ctx.projects().findAll().size());
    }

    @Test
    void create_showsTheErrors() {
        assertEquals(Optional.of("Project name is required\nKey must be 2 to 5 capital letters"),
                form.create("", "m", "", ctx.workflows().defaultWorkflowId(), admin));
        assertTrue(form.created().isEmpty());
        User dev = ctx.users().create("hamza", "Hamza", "password1".toCharArray(), Set.of(Role.DEVELOPER), admin);
        assertTrue(form.create("Mobile", "MOB", "", ctx.workflows().defaultWorkflowId(), dev).isPresent());
        assertTrue(ctx.projects().findAll().isEmpty());
    }
}
