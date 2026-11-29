package com.shortener.core;

import com.shortener.core.service.LinkServiceImpl;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ExpirationScheduler implements AutoCloseable {

    private final LinkServiceImpl service;
    private final Duration interval;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "expiration-cleaner");
        thread.setDaemon(true);
        return thread;
    });

    public ExpirationScheduler(LinkServiceImpl service, Duration interval) {
        this.service = service;
        this.interval = interval;
    }

    public void start() {
        long millis = interval.toMillis();
        executor.scheduleWithFixedDelay(this::runSafely, millis, millis, TimeUnit.MILLISECONDS);
    }

    private void runSafely() {
        try {
            service.purgeExpired();
        } catch (RuntimeException e) {
            System.err.println("Ошибка фоновой очистки: " + e);
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
