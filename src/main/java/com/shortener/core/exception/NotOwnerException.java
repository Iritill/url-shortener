package com.shortener.core.exception;

public class NotOwnerException extends ShortenerException {
    private static final long serialVersionUID = 1L;

    public NotOwnerException(String code) {
        super("Ссылка \"" + code + "\" принадлежит другому пользователю: изменять и удалять её может только владелец.");
    }
}
