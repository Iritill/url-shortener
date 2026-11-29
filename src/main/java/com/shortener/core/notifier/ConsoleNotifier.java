package com.shortener.core.notifier;

import com.shortener.core.model.AppConfig;
import com.shortener.core.model.Link;

import java.io.PrintStream;

public class ConsoleNotifier implements Notifier {

    private final PrintStream out;
    private final AppConfig config;

    public ConsoleNotifier(PrintStream out, AppConfig config) {
        this.out = out;
        this.config = config;
    }

    @Override
    public void onLimitReached(Link link) {
        out.println();
        out.println("[УВЕДОМЛЕНИЕ] Лимит переходов исчерпан: " + config.shortUrl(link.code())
                + " (" + link.clicks() + "/" + link.maxClicks() + "), владелец " + link.ownerId()
                + ". Дальнейшие переходы заблокированы; лимит можно увеличить командой edit.");
    }

    @Override
    public void onExpired(Link link) {
        out.println();
        out.println("[УВЕДОМЛЕНИЕ] Срок жизни ссылки " + config.shortUrl(link.code())
                + " истёк, ссылка удалена (владелец " + link.ownerId() + ").");
    }
}
