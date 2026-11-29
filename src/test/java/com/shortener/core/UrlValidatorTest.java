package com.shortener.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.shortener.core.exception.ValidationException;
import com.shortener.core.utils.UrlValidator;
import org.junit.jupiter.api.Test;

class UrlValidatorTest {

    @Test
    void acceptsHttpAndHttpsAndTrims() {
        assertEquals("https://example.com/a?b=1#c", UrlValidator.validate("  https://example.com/a?b=1#c "));
        assertEquals("HTTP://example.com", UrlValidator.validate("HTTP://example.com"));
    }

    @Test
    void rejectsOtherSchemesAndGarbage() {
        assertThrows(ValidationException.class, () -> UrlValidator.validate("file:///etc/passwd"));
        assertThrows(ValidationException.class, () -> UrlValidator.validate("example.com"));
        assertThrows(ValidationException.class, () -> UrlValidator.validate("https:///path"));
        assertThrows(ValidationException.class, () -> UrlValidator.validate("http://exa mple.com"));
    }

    @Test
    void rejectsTooLongUrl() {
        String url = "https://example.com/" + "a".repeat(UrlValidator.MAX_LENGTH);
        assertThrows(ValidationException.class, () -> UrlValidator.validate(url));
    }
}
