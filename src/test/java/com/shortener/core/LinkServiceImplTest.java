package com.shortener.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shortener.core.TestSupport.MutableClock;
import com.shortener.core.TestSupport.RecordingNotifier;
import com.shortener.core.TestSupport.SequenceCodeGenerator;
import com.shortener.core.dao.InMemoryLinkRepository;
import com.shortener.core.exception.*;
import com.shortener.core.generator.RandomCodeGenerator;
import com.shortener.core.model.Link;
import com.shortener.core.service.LinkServiceImpl;

import java.time.Clock;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class LinkServiceImplTest {

    private static final String URL = "https://example.com/page";

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    private MutableClock clock;
    private RecordingNotifier notifier;
    private InMemoryLinkRepository repository;
    private LinkServiceImpl service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock();
        notifier = new RecordingNotifier();
        repository = new InMemoryLinkRepository();
        service = new LinkServiceImpl(repository, new RandomCodeGenerator(), notifier, TestSupport.config(), clock);
    }

    @Test
    void createUsesDefaultsFromConfig() {
        Link link = service.create(alice, URL, null, null);

        assertEquals(3, link.maxClicks());
        assertEquals(0, link.clicks());
        assertEquals(clock.instant().plus(Duration.ofHours(1)), link.expiresAt());
        assertEquals(7, link.code().length());
        assertEquals(alice, link.ownerId());
    }

    @Test
    void createAcceptsCustomLimitAndTtl() {
        Link link = service.create(alice, URL, 5, Duration.ofMinutes(10));

        assertEquals(5, link.maxClicks());
        assertEquals(clock.instant().plus(Duration.ofMinutes(10)), link.expiresAt());
    }

    @Test
    void sameUrlGetsUniqueCodesForDifferentUsersAndRepeatedCalls() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            codes.add(service.create(alice, URL, null, null).code());
            codes.add(service.create(bob, URL, null, null).code());
        }
        assertEquals(400, codes.size());
    }

    @Test
    void codeCollisionIsRetried() {
        service = new LinkServiceImpl(repository, new SequenceCodeGenerator("AAAAAAA", "AAAAAAA", "BBBBBBB"),
                notifier, TestSupport.config(), clock);

        Link first = service.create(alice, URL, null, null);
        Link second = service.create(bob, URL, null, null);

        assertEquals("AAAAAAA", first.code());
        assertEquals("BBBBBBB", second.code());
        assertEquals(alice, repository.findByCode("AAAAAAA").orElseThrow().ownerId());
    }

    @Test
    void userHasSeveralLinksAndSeesOnlyOwn() {
        service.create(alice, URL, null, null);
        service.create(alice, "https://example.org", null, null);
        service.create(bob, URL, null, null);

        assertEquals(2, service.list(alice).size());
        assertEquals(1, service.list(bob).size());
        assertTrue(service.list(UUID.randomUUID()).isEmpty());
    }

    @Test
    void openReturnsOriginalUrlAndCountsClicks() {
        Link link = service.create(alice, URL, 3, null);

        assertEquals(URL, service.open(link.code()));
        assertEquals(URL, service.open(link.code()));

        assertEquals(2, service.info(alice, link.code()).clicks());
    }

    @Test
    void openBlocksAfterLimitAndNotifiesOnce() {
        Link link = service.create(alice, URL, 2, null);
        service.open(link.code());
        service.open(link.code());

        assertThrows(ClickLimitExceededException.class, () -> service.open(link.code()));
        assertThrows(ClickLimitExceededException.class, () -> service.open(link.code()));

        assertEquals(1, notifier.limitReached.size());
        assertEquals(link.code(), notifier.limitReached.get(0).code());
        assertEquals(2, service.info(alice, link.code()).clicks());
    }

    @Test
    void raisingLimitUnblocksLink() {
        Link link = service.create(alice, URL, 1, null);
        service.open(link.code());
        assertThrows(ClickLimitExceededException.class, () -> service.open(link.code()));

        service.update(alice, link.code(), 5, null);

        assertEquals(URL, service.open(link.code()));
    }

    @Test
    void expiredLinkIsDeletedOnOpenAndOwnerIsNotified() {
        Link link = service.create(alice, URL, null, Duration.ofMinutes(5));
        clock.advance(Duration.ofMinutes(5));

        assertThrows(LinkExpiredException.class, () -> service.open(link.code()));

        assertFalse(repository.exists(link.code()));
        assertEquals(1, notifier.expired.size());
        assertThrows(LinkNotFoundException.class, () -> service.open(link.code()));
    }

    @Test
    void openUnknownCodeFails() {
        assertThrows(LinkNotFoundException.class, () -> service.open("nope"));
        assertThrows(LinkNotFoundException.class, () -> service.open(null));
    }

    @Test
    void ownerCanUpdateLimitAndTtl() {
        Link link = service.create(alice, URL, 2, Duration.ofMinutes(5));
        clock.advance(Duration.ofMinutes(1));

        Link updated = service.update(alice, link.code(), 10, Duration.ofHours(2));

        assertEquals(10, updated.maxClicks());
        assertEquals(clock.instant().plus(Duration.ofHours(2)), updated.expiresAt());
    }

    @Test
    void nonOwnerCannotUpdateDeleteOrInspect() {
        Link link = service.create(alice, URL, 2, null);

        assertThrows(NotOwnerException.class, () -> service.update(bob, link.code(), 50, null));
        assertThrows(NotOwnerException.class, () -> service.delete(bob, link.code()));
        assertThrows(NotOwnerException.class, () -> service.info(bob, link.code()));

        Link stored = repository.findByCode(link.code()).orElseThrow();
        assertEquals(2, stored.maxClicks());
    }

    @Test
    void ownerCanDelete() {
        Link link = service.create(alice, URL, null, null);

        service.delete(alice, link.code());

        assertFalse(repository.exists(link.code()));
        assertThrows(LinkNotFoundException.class, () -> service.delete(alice, link.code()));
    }

    @Test
    void invalidUrlsAreRejected() {
        for (String bad : List.of("", "   ", "not a url", "ftp://example.com", "http://", "javascript:alert(1)")) {
            assertThrows(ValidationException.class, () -> service.create(alice, bad, null, null), bad);
        }
        assertThrows(ValidationException.class, () -> service.create(alice, null, null, null));
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void limitBoundsAreValidated() {
        assertThrows(ValidationException.class, () -> service.create(alice, URL, 0, null));
        assertThrows(ValidationException.class, () -> service.create(alice, URL, -1, null));
        assertThrows(ValidationException.class, () -> service.create(alice, URL, 101, null));
    }

    @Test
    void ttlBoundsAreValidated() {
        assertThrows(ValidationException.class, () -> service.create(alice, URL, null, Duration.ZERO));
        assertThrows(ValidationException.class, () -> service.create(alice, URL, null, Duration.ofSeconds(-5)));
        assertThrows(ValidationException.class, () -> service.create(alice, URL, null, Duration.ofDays(8)));
    }

    @Test
    void updateRequiresAtLeastOneParameterAndValidatesValues() {
        Link link = service.create(alice, URL, null, null);

        assertThrows(ValidationException.class, () -> service.update(alice, link.code(), null, null));
        assertThrows(ValidationException.class, () -> service.update(alice, link.code(), 0, null));
        assertThrows(ValidationException.class, () -> service.update(alice, link.code(), null, Duration.ofDays(99)));
    }

    @Test
    void purgeExpiredRemovesOnlyExpiredLinks() {
        Link shortLived = service.create(alice, URL, null, Duration.ofMinutes(1));
        Link longLived = service.create(bob, URL, null, Duration.ofHours(5));
        clock.advance(Duration.ofMinutes(2));

        assertEquals(1, service.purgeExpired());

        assertFalse(repository.exists(shortLived.code()));
        assertTrue(repository.exists(longLived.code()));
        assertEquals(List.of(shortLived.code()), notifier.expired.stream().map(Link::code).toList());
        assertEquals(0, service.purgeExpired());
    }

    @Nested
    class ExpirationSchedulerTest {

        @Test
        void backgroundCleanupDeletesExpiredLinksAndNotifies() throws InterruptedException {
            InMemoryLinkRepository repository = new InMemoryLinkRepository();
            RecordingNotifier notifier = new RecordingNotifier();
            LinkServiceImpl service = new LinkServiceImpl(repository, new RandomCodeGenerator(), notifier,
                    TestSupport.config(), Clock.systemUTC());
            Link link = service.create(UUID.randomUUID(), "https://example.com", null, Duration.ofMillis(100));

            try (ExpirationScheduler scheduler = new ExpirationScheduler(service, Duration.ofMillis(50))) {
                scheduler.start();
                long deadline = System.currentTimeMillis() + 5_000;
                while (repository.exists(link.code()) && System.currentTimeMillis() < deadline) {
                    Thread.sleep(25);
                }
            }

            assertFalse(repository.exists(link.code()), "ссылка должна быть удалена автоматически");
            assertTrue(notifier.expired.stream().anyMatch(l -> l.code().equals(link.code())));
        }
    }
}
