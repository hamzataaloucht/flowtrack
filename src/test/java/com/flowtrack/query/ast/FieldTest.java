package com.flowtrack.query.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FieldTest {

    @Test
    void fromNameIgnoresCase() {
        assertEquals(Optional.of(Field.PRIORITY), Field.fromName("Priority"));
        assertEquals(Optional.of(Field.POINTS), Field.fromName(" points "));
        assertEquals(Optional.empty(), Field.fromName("foo"));
        assertEquals(Optional.empty(), Field.fromName(null));
    }

    // The field table of the specification: operators, IS EMPTY and sorting.
    @ParameterizedTest
    @CsvSource(delimiterString = "|", value = {
        "STATUS|= != IN|false|false",
        "TYPE|= != IN|false|true",
        "PRIORITY|= != < <= > >= IN|false|true",
        "ASSIGNEE|= != IN|true|false",
        "REPORTER|= != IN|false|false",
        "LABEL|= != IN|true|false",
        "COMPONENT|= != IN|true|false",
        "SPRINT|= !=|true|false",
        "POINTS|= != < <= > >=|true|true",
        "CREATED|= < <= > >=|false|true",
        "UPDATED|= < <= > >=|false|true",
        "RESOLVED|= < <= > >=|true|true",
        "TEXT|~|false|false",
        "KEY|= ~|false|true"
    })
    void fieldTable(Field field, String operators, boolean canBeEmpty, boolean sortable) {
        Set<String> expected = Set.of(operators.split(" "));
        Set<String> allowed = Stream.of(Operator.values()).filter(field::allows).map(Operator::symbol)
                .collect(Collectors.toSet());
        assertEquals(expected, allowed, field.name());
        assertEquals(canBeEmpty, field.canBeEmpty(), field.name());
        assertEquals(sortable, field.sortable(), field.name());
    }

    @Test
    void sortColumnsComeFromTheEnum() {
        assertEquals("i.priority", Field.PRIORITY.sortColumn());
        assertEquals("i.story_points", Field.POINTS.sortColumn());
        assertThrows(IllegalStateException.class, Field.TEXT::sortColumn);
    }

    @Test
    void orderingOperators() {
        assertEquals(EnumSet.of(Operator.LT, Operator.LTE, Operator.GT, Operator.GTE),
                Stream.of(Operator.values()).filter(Operator::isOrdering).collect(Collectors.toCollection(() -> EnumSet.noneOf(Operator.class))));
        assertFalse(Operator.EQ.isOrdering());
        assertTrue(Field.CREATED.kind() == FieldKind.DATE);
    }
}
