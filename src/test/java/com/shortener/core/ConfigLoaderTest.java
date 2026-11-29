package com.shortener.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shortener.core.utils.ConfigLoader;
import com.shortener.core.model.AppConfig;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigLoaderTest {

    @TempDir
    Path tmp;

    @Test
    void loadsDefaultsFromClasspath() throws IOException {
        AppConfig config = ConfigLoader.load(null);

        assertEquals(7, config.codeLength());
        assertEquals(Duration.ofHours(24), config.defaultTtl());
        assertEquals(10, config.defaultMaxClicks());
    }

    @Test
    void externalFileOverridesOnlyGivenKeys() throws IOException {
        Path file = tmp.resolve("custom.properties");
        Files.writeString(file, "shortener.default-max-clicks=42\nshortener.default-ttl=15m\n",
                StandardCharsets.UTF_8);

        AppConfig config = ConfigLoader.load(file);

        assertEquals(42, config.defaultMaxClicks());
        assertEquals(Duration.ofMinutes(15), config.defaultTtl());
        assertEquals(7, config.codeLength());
    }

    @Test
    void invalidValueGivesClearError() throws IOException {
        Path file = tmp.resolve("bad.properties");
        Files.writeString(file, "shortener.code-length=abc\n", StandardCharsets.UTF_8);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> ConfigLoader.load(file));
        assertTrue(e.getMessage().contains("shortener.code-length"));
    }

    @Test
    void invalidDurationGivesClearError() throws IOException {
        Path file = tmp.resolve("bad2.properties");
        Files.writeString(file, "shortener.max-ttl=forever\n", StandardCharsets.UTF_8);

        assertThrows(IllegalArgumentException.class, () -> ConfigLoader.load(file));
    }

    @Test
    void missingFileIsReported() {
        assertThrows(IOException.class, () -> ConfigLoader.load(tmp.resolve("absent.properties")));
    }
}
