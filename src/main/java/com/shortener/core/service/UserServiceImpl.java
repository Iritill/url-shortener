package com.shortener.core.service;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class UserServiceImpl implements UserService {

    private final Set<UUID> users = ConcurrentHashMap.newKeySet();

    public UUID register() {
        UUID id = UUID.randomUUID();
        users.add(id);
        return id;
    }

    public boolean exists(UUID id) {
        return id != null && users.contains(id);
    }
}
