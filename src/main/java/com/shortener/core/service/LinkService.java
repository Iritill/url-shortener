package com.shortener.core.service;

import com.shortener.core.model.Link;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

public interface LinkService {

    Link create(UUID ownerId, String url, Integer maxClicks, Duration ttl);

    String open(String code);

    List<Link> list(UUID ownerId);

    Link info(UUID ownerId, String code);

    Link update(UUID ownerId, String code, Integer maxClicks, Duration ttl);

    void delete(UUID ownerId, String code);

    int purgeExpired();
}
