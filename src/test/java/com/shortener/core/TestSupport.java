package com.shortener.core;

import com.shortener.core.generator.CodeGenerator;
import com.shortener.core.model.AppConfig;
import com.shortener.core.model.Link;
import com.shortener.core.notifier.Notifier;
import com.shortener.core.opener.UrlOpener;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class TestSupport {

    private TestSupport() {
    }

    public static AppConfig config() {
        return new AppConfig("https://sho.rt/", 7, Duration.ofHours(1), Duration.ofDays(7), 3, 100,
                Duration.ofSeconds(1));
    }

    public static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");

        public void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    public static final class RecordingNotifier implements Notifier {
        public final List<Link> limitReached = new ArrayList<>();
        public final List<Link> expired = new ArrayList<>();

        @Override
        public void onLimitReached(Link link) {
            limitReached.add(link);
        }

        @Override
        public void onExpired(Link link) {
            expired.add(link);
        }
    }

    public static final class SequenceCodeGenerator implements CodeGenerator {
        private final Deque<String> codes = new ArrayDeque<>();

        public SequenceCodeGenerator(String... values) {
            codes.addAll(List.of(values));
        }

        @Override
        public String next(int length) {
            return codes.removeFirst();
        }
    }

    public static final class RecordingOpener implements UrlOpener {
        public final List<String> opened = new ArrayList<>();

        @Override
        public void open(String url) {
            opened.add(url);
        }
    }
}
