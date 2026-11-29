package com.shortener.core.exception;

public class AuthRequiredException extends ShortenerException {
    private static final long serialVersionUID = 1L;

    public AuthRequiredException() {
        super("Сначала выполните команду register (новый пользователь) или login <uuid>.");
    }
}
