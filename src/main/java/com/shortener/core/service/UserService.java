package com.shortener.core.service;

import java.util.UUID;

public interface UserService {

    UUID register();

    boolean exists(UUID id);
}
