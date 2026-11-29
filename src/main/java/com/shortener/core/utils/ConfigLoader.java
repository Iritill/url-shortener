package com.shortener.core.utils;

import com.shortener.core.model.AppConfig;
import com.shortener.core.exception.ShortenerException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Properties;

public final class ConfigLoader {

    private static final String DEFAULT_RESOURCE = "/app.properties";

    private ConfigLoader() {
    }

    public static AppConfig load(Path externalFile) throws IOException {
        Properties defaults = new Properties();
        try (InputStream in = ConfigLoader.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in == null) {
                throw new IOException("Не найден ресурс " + DEFAULT_RESOURCE);
            }
            defaults.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        Properties props = new Properties(defaults);
        if (externalFile != null) {
            try (Reader reader = Files.newBufferedReader(externalFile, StandardCharsets.UTF_8)) {
                props.load(reader);
            }
        }
        return fromProperties(props);
    }

    static AppConfig fromProperties(Properties p) {
        return new AppConfig(
                text(p, "shortener.base-url"),
                integer(p, "shortener.code-length"),
                duration(p, "shortener.default-ttl"),
                duration(p, "shortener.max-ttl"),
                integer(p, "shortener.default-max-clicks"),
                integer(p, "shortener.max-max-clicks"),
                duration(p, "shortener.cleanup-interval"));
    }

    private static String text(Properties p, String key) {
        String value = p.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Не задан параметр " + key);
        }
        return value.trim();
    }

    private static int integer(Properties p, String key) {
        String value = text(p, key);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Параметр " + key + " должен быть целым числом, а не \"" + value + "\"");
        }
    }

    private static Duration duration(Properties p, String key) {
        try {
            return DurationParser.parse(text(p, key));
        } catch (ShortenerException e) {
            throw new IllegalArgumentException("Параметр " + key + ": " + e.getMessage());
        }
    }
}
