package com.shortener.core.dao;

import com.shortener.core.model.Link;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryLinkRepository implements LinkRepository {

    private static final Comparator<Link> ORDER =
            Comparator.comparing(Link::createdAt).thenComparing(Link::code);

    private final Map<String, Link> storage = new ConcurrentHashMap<>();

    @Override
    public Optional<Link> findByCode(String code) {
        return Optional.ofNullable(storage.get(code));
    }

    @Override
    public boolean exists(String code) {
        return storage.containsKey(code);
    }

    @Override
    public void save(Link link) {
        storage.put(link.code(), link);
    }

    @Override
    public boolean delete(String code) {
        return storage.remove(code) != null;
    }

    @Override
    public List<Link> findByOwner(UUID ownerId) {
        return storage.values().stream()
                .filter(link -> link.ownerId().equals(ownerId))
                .sorted(ORDER)
                .toList();
    }

    @Override
    public List<Link> findAll() {
        return storage.values().stream().sorted(ORDER).toList();
    }
}
