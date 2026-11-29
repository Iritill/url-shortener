package com.shortener.core.utils;

import com.shortener.core.exception.ValidationException;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

public final class UrlValidator {

    public static final int MAX_LENGTH = 2048;

    private UrlValidator() {
    }

    public static String validate(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("URL не указан.");
        }
        String url = raw.trim();
        if (url.length() > MAX_LENGTH) {
            throw new ValidationException("URL слишком длинный (максимум " + MAX_LENGTH + " символов).");
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            throw new ValidationException("Некорректный URL: " + url);
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new ValidationException("Поддерживаются только ссылки http:// и https://.");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new ValidationException("В URL не указан хост: " + url);
        }
        return url;
    }
}
