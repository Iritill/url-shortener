package com.shortener.core.exception;

public class LinkNotFoundException extends ShortenerException {
    private static final long serialVersionUID = 1L;

    public LinkNotFoundException(String code) {
        super("Ссылка \"" + code + "\" не найдена или уже удалена.");
    }
}
