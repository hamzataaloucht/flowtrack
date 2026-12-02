package com.flowtrack.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher(1000);

    @Test
    void rightPasswordTrueWrongPasswordFalse() {
        String stored = hasher.hash("secret123".toCharArray());
        assertTrue(hasher.verify("secret123".toCharArray(), stored));
        assertFalse(hasher.verify("secret124".toCharArray(), stored));
    }

    @Test
    void samePasswordTwiceGivesDifferentStrings() {
        assertNotEquals(hasher.hash("secret123".toCharArray()), hasher.hash("secret123".toCharArray()));
    }

    @Test
    void storedFormatHasFourParts() {
        String[] parts = hasher.hash("secret123".toCharArray()).split("\\$");
        assertEquals(4, parts.length);
        assertEquals("pbkdf2", parts[0]);
        assertEquals("1000", parts[1]);
    }

    @Test
    void verifyReadsTheIterationsFromTheStoredString() {
        String stored = new PasswordHasher(500).hash("secret123".toCharArray());
        assertTrue(hasher.verify("secret123".toCharArray(), stored));
    }

    @Test
    void garbageNeverVerifies() {
        assertFalse(hasher.verify("x".toCharArray(), "test"));
        assertFalse(hasher.verify("x".toCharArray(), null));
        assertFalse(hasher.verify("x".toCharArray(), "pbkdf2$abc$!!$!!"));
    }

    @Test
    void clearWipesThePassword() {
        char[] pw = "secret123".toCharArray();
        PasswordHasher.clear(pw);
        assertEquals("\0".repeat(9), new String(pw));
    }
}
