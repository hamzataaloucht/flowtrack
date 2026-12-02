package com.flowtrack.sprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flowtrack.api.Sprint;
import com.flowtrack.api.SprintStatus;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SprintValidatorTest {

    private static final LocalDate DEC_1 = LocalDate.of(2026, 12, 1);
    private final SprintValidator validator = new SprintValidator();
    private final Sprint sprint1 = new Sprint(1, 1, "Sprint 1", "", LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 21),
            20, null, SprintStatus.PLANNED);

    private Sprint sprint(String name, LocalDate start, LocalDate end, int capacity) {
        return new Sprint(0, 1, name, "", start, end, capacity, null, SprintStatus.PLANNED);
    }

    private List<String> errors(Sprint s) {
        return validator.validate(s, List.of(sprint1));
    }

    @Test
    void validSprintHasNoError() {
        assertTrue(errors(sprint("Sprint 2", DEC_1, DEC_1.plusDays(13), 20)).isEmpty());
    }

    @Test
    void s1NameRequiredAndUniqueIgnoringCase() {
        assertEquals(List.of("Sprint name is required"), errors(sprint(" ", DEC_1, DEC_1, 0)));
        assertEquals(List.of("A sprint named 'sprint 1' already exists"), errors(sprint("sprint 1", DEC_1, DEC_1, 0)));
    }

    @Test
    void s2EndAfterStart() {
        assertEquals(List.of("The end date must be after the start date"), errors(sprint("S", DEC_1, DEC_1.minusDays(1), 0)));
    }

    // Lengths 1 and 28 are fine, 29 is not (both dates count).
    @ParameterizedTest
    @CsvSource({"0, true", "27, true", "28, false"})
    void s3OneToTwentyEightDays(int extraDays, boolean valid) {
        List<String> e = errors(sprint("S", DEC_1, DEC_1.plusDays(extraDays), 0));
        assertEquals(valid ? List.of() : List.of("A sprint lasts 1 to 28 days"), e);
    }

    @ParameterizedTest
    @CsvSource({"-1, false", "0, true", "500, true", "501, false"})
    void s4Capacity(int capacity, boolean valid) {
        List<String> e = errors(sprint("S", DEC_1, DEC_1, capacity));
        assertEquals(valid ? List.of() : List.of("Capacity must be between 0 and 500"), e);
    }

    @Test
    void s5NoOverlapWithAnOpenSprint() {
        assertEquals(List.of("Overlaps with 'Sprint 1' (10–21 Nov)"),
                errors(sprint("Sprint 2", LocalDate.of(2026, 11, 21), LocalDate.of(2026, 11, 30), 10)));
        Sprint closed = new Sprint(1, 1, "Sprint 1", "", sprint1.startDate(), sprint1.endDate(), 20, 18, SprintStatus.CLOSED);
        assertTrue(validator.validate(sprint("Sprint 2", LocalDate.of(2026, 11, 15), LocalDate.of(2026, 11, 30), 10),
                List.of(closed)).isEmpty());
    }

    @Test
    void editingASprintDoesNotClashWithItself() {
        assertTrue(validator.validate(sprint1, List.of(sprint1)).isEmpty());
    }

    @Test
    void rangeAcrossTwoMonths() {
        assertEquals("28 Nov–5 Dec", SprintValidator.range(LocalDate.of(2026, 11, 28), LocalDate.of(2026, 12, 5)));
    }
}
