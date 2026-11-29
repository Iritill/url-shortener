package com.shortener.core.service;

import com.shortener.core.dao.LinkRepository;
import com.shortener.core.exception.*;
import com.shortener.core.generator.CodeGenerator;
import com.shortener.core.model.AppConfig;
import com.shortener.core.model.Link;
import com.shortener.core.notifier.Notifier;
import com.shortener.core.utils.DurationParser;
import com.shortener.core.utils.UrlValidator;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class LinkServiceImpl implements LinkService {

    private static final int MAX_CODE_ATTEMPTS = 50;

    private final LinkRepository repository;
    private final CodeGenerator codeGenerator;
    private final Notifier notifier;
    private final AppConfig config;
    private final Clock clock;

    public LinkServiceImpl(
            LinkRepository repository,
            CodeGenerator codeGenerator,
            Notifier notifier,
            AppConfig config,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository);
        this.codeGenerator = Objects.requireNonNull(codeGenerator);
        this.notifier = Objects.requireNonNull(notifier);
        this.config = Objects.requireNonNull(config);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public synchronized Link create(UUID ownerId, String url, Integer maxClicks, Duration ttl) {
        Objects.requireNonNull(ownerId, "ownerId");
        String validUrl = UrlValidator.validate(url);
        int limit = maxClicks == null ? config.defaultMaxClicks() : checkLimit(maxClicks);
        Duration lifetime = ttl == null ? config.defaultTtl() : checkTtl(ttl);
        Instant now = clock.instant();
        Link link = new Link(uniqueCode(), ownerId, validUrl, now, now.plus(lifetime), limit, 0);
        repository.save(link);
        return link;
    }

    @Override
    public synchronized String open(String code) {
        Link link = repository.findByCode(code == null ? "" : code)
                .orElseThrow(() -> new LinkNotFoundException(code));
        if (link.isExpired(clock.instant())) {
            expire(link);
            throw new LinkExpiredException(link.code());
        }
        if (link.isLimitExhausted()) {
            throw new ClickLimitExceededException(link.code(), link.maxClicks());
        }
        Link updated = link.withClicks(link.clicks() + 1);
        repository.save(updated);
        if (updated.isLimitExhausted()) {
            notifier.onLimitReached(updated);
        }
        return updated.originalUrl();
    }

    @Override
    public synchronized List<Link> list(UUID ownerId) {
        purgeExpired();
        return repository.findByOwner(ownerId);
    }

    @Override
    public synchronized Link info(UUID ownerId, String code) {
        return requireOwned(ownerId, code);
    }

    @Override
    public synchronized Link update(UUID ownerId, String code, Integer maxClicks, Duration ttl) {
        if (maxClicks == null && ttl == null) {
            throw new ValidationException("Укажите хотя бы один параметр: --limit или --ttl.");
        }
        Link updated = requireOwned(ownerId, code);
        if (maxClicks != null) {
            updated = updated.withMaxClicks(checkLimit(maxClicks));
        }
        if (ttl != null) {
            updated = updated.withExpiresAt(clock.instant().plus(checkTtl(ttl)));
        }
        repository.save(updated);
        return updated;
    }

    @Override
    public synchronized void delete(UUID ownerId, String code) {
        Link link = requireOwned(ownerId, code);
        repository.delete(link.code());
    }

    @Override
    public synchronized int purgeExpired() {
        Instant now = clock.instant();
        int removed = 0;
        for (Link link : repository.findAll()) {
            if (link.isExpired(now)) {
                expire(link);
                removed++;
            }
        }
        return removed;
    }

    private Link requireOwned(UUID ownerId, String code) {
        Link link = repository.findByCode(code == null ? "" : code)
                .orElseThrow(() -> new LinkNotFoundException(code));
        if (link.isExpired(clock.instant())) {
            expire(link);
            throw new LinkExpiredException(link.code());
        }
        if (!link.ownerId().equals(ownerId)) {
            throw new NotOwnerException(link.code());
        }
        return link;
    }

    private void expire(Link link) {
        repository.delete(link.code());
        notifier.onExpired(link);
    }

    private int checkLimit(int value) {
        if (value < 1 || value > config.maxMaxClicks()) {
            throw new ValidationException(
                    "Лимит переходов должен быть в диапазоне 1.." + config.maxMaxClicks() + ".");
        }
        return value;
    }

    private Duration checkTtl(Duration value) {
        if (value.isZero() || value.isNegative()) {
            throw new ValidationException("Срок жизни должен быть положительным.");
        }
        if (value.compareTo(config.maxTtl()) > 0) {
            throw new ValidationException(
                    "Срок жизни не может превышать " + DurationParser.format(config.maxTtl()) + ".");
        }
        return value;
    }

    private String uniqueCode() {
        for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
            String code = codeGenerator.next(config.codeLength());
            if (!repository.exists(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Не удалось подобрать уникальный код ссылки");
    }
}
