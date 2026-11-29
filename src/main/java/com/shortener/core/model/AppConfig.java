package com.shortener.core.model;

import java.time.Duration;
import java.util.Objects;

public record AppConfig(
        String baseUrl,
        int codeLength,
        Duration defaultTtl,
        Duration maxTtl,
        int defaultMaxClicks,
        int maxMaxClicks,
        Duration cleanupInterval) {

    public AppConfig {
        Objects.requireNonNull(baseUrl, "baseUrl");
        Objects.requireNonNull(defaultTtl, "defaultTtl");
        Objects.requireNonNull(maxTtl, "maxTtl");
        Objects.requireNonNull(cleanupInterval, "cleanupInterval");
        if (baseUrl.isBlank()) {
            throw new IllegalArgumentException("base-url не должен быть пустым");
        }
        if (!baseUrl.endsWith("/")) {
            baseUrl = baseUrl + "/";
        }
        if (codeLength < 4 || codeLength > 32) {
            throw new IllegalArgumentException("code-length должен быть в диапазоне 4..32");
        }
        requirePositive(defaultTtl, "default-ttl");
        requirePositive(maxTtl, "max-ttl");
        requirePositive(cleanupInterval, "cleanup-interval");
        if (defaultTtl.compareTo(maxTtl) > 0) {
            throw new IllegalArgumentException("default-ttl не может быть больше max-ttl");
        }
        if (maxMaxClicks < 1) {
            throw new IllegalArgumentException("max-max-clicks должен быть >= 1");
        }
        if (defaultMaxClicks < 1 || defaultMaxClicks > maxMaxClicks) {
            throw new IllegalArgumentException("default-max-clicks должен быть в диапазоне 1..max-max-clicks");
        }
    }

    private static void requirePositive(Duration value, String name) {
        if (value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException(name + " должен быть положительным");
        }
    }

    public String shortUrl(String code) {
        return baseUrl + code;
    }
}
