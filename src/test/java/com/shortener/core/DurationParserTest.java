package com.shortener.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;

import com.shortener.core.exception.ValidationException;
import com.shortener.core.utils.DurationParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DurationParserTest {

    @Test
    void parsesAllUnits() {
        assertEquals(Duration.ofSeconds(30), DurationParser.parse("30s"));
        assertEquals(Duration.ofMinutes(10), DurationParser.parse("10m"));
        assertEquals(Duration.ofHours(2), DurationParser.parse("2h"));
        assertEquals(Duration.ofDays(7), DurationParser.parse("7d"));
    }

    @Test
    void isCaseAndWhitespaceTolerant() {
        assertEquals(Duration.ofMinutes(5), DurationParser.parse("  5M "));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "abc", "10", "0s", "-5m", "10x", "1.5h", "99999999999d"})
    void rejectsInvalidValues(String value) {
        assertThrows(ValidationException.class, () -> DurationParser.parse(value));
    }

    @Test
    void rejectsNull() {
        assertThrows(ValidationException.class, () -> DurationParser.parse(null));
    }

    @Test
    void formatsDurations() {
        assertEquals("1d 2h 3m 4s", DurationParser.format(Duration.ofSeconds(86_400 + 7_200 + 180 + 4)));
        assertEquals("30m", DurationParser.format(Duration.ofMinutes(30)));
        assertEquals("0s", DurationParser.format(Duration.ofSeconds(-3)));
    }
}
