package com.shortener.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;

import com.shortener.core.model.AppConfig;
import org.junit.jupiter.api.Test;

class AppConfigTest {

    @Test
    void addsTrailingSlashToBaseUrl() {
        AppConfig config = new AppConfig("https://a.b", 7, Duration.ofHours(1), Duration.ofDays(1), 1, 10,
                Duration.ofSeconds(1));
        assertEquals("https://a.b/abc", config.shortUrl("abc"));
    }

    @Test
    void rejectsInconsistentValues() {
        Duration h = Duration.ofHours(1);
        assertThrows(IllegalArgumentException.class, () -> new AppConfig("u", 3, h, h, 1, 10, h));
        assertThrows(IllegalArgumentException.class, () -> new AppConfig("u", 7, Duration.ofDays(2), h, 1, 10, h));
        assertThrows(IllegalArgumentException.class, () -> new AppConfig("u", 7, h, h, 11, 10, h));
        assertThrows(IllegalArgumentException.class, () -> new AppConfig("u", 7, h, h, 1, 10, Duration.ZERO));
    }
}
