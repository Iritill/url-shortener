package com.shortener.core.dao;

import com.shortener.core.model.Link;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LinkRepository {

    Optional<Link> findByCode(String code);

    boolean exists(String code);

    void save(Link link);

    boolean delete(String code);

    List<Link> findByOwner(UUID ownerId);

    List<Link> findAll();
}
