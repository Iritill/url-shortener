package com.shortener.core.model;

import java.time.Instant;
import java.util.UUID;

public record Link(
        String code,
        UUID ownerId,
        String originalUrl,
        Instant createdAt,
        Instant expiresAt,
        int maxClicks,
        int clicks) {

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isLimitExhausted() {
        return clicks >= maxClicks;
    }

    public int remainingClicks() {
        return Math.max(0, maxClicks - clicks);
    }

    public Link withClicks(int newClicks) {
        return new Link(code, ownerId, originalUrl, createdAt, expiresAt, maxClicks, newClicks);
    }

    public Link withMaxClicks(int newMaxClicks) {
        return new Link(code, ownerId, originalUrl, createdAt, expiresAt, newMaxClicks, clicks);
    }

    public Link withExpiresAt(Instant newExpiresAt) {
        return new Link(code, ownerId, originalUrl, createdAt, newExpiresAt, maxClicks, clicks);
    }
}
