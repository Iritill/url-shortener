package com.shortener.core.notifier;

import com.shortener.core.model.Link;

public interface Notifier {

    void onLimitReached(Link link);

    void onExpired(Link link);
}
