package com.shortener.core.exception;

public class LinkExpiredException extends ShortenerException {
    private static final long serialVersionUID = 1L;

    public LinkExpiredException(String code) {
        super("Срок жизни ссылки \"" + code + "\" истёк, ссылка удалена.");
    }
}
