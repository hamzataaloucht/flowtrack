package com.flowtrack.issue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProjectValidatorTest {

    private final ProjectValidator validator = new ProjectValidator();

    @ParameterizedTest
    @CsvSource({"FT, true", "ABCDE, true", "F, false", "ABCDEF, false", "ft, false", "F1, false", "'F T', false"})
    void keyRules(String key, boolean valid) {
        List<String> errors = validator.validate("FlowTrack", key);
        assertEquals(valid ? List.of() : List.of("Key must be 2 to 5 capital letters"), errors);
    }

    @Test
    void nameBoundaries() {
        assertEquals(List.of("Project name is required"), validator.validate("   ", "FT"));
        assertTrue(validator.validate("x".repeat(60), "FT").isEmpty());
        assertEquals(List.of("Project name is too long (max 60)"), validator.validate("x".repeat(61), "FT"));
    }

    @Test
    void bothErrorsTogether() {
        assertEquals(List.of("Project name is required", "Key must be 2 to 5 capital letters"), validator.validate(null, null));
    }
}
