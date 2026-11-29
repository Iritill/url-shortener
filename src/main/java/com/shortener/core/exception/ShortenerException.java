package com.shortener.core.exception;

public class ShortenerException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ShortenerException(String message) {
        super(message);
    }
}
