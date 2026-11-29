package com.shortener.core.exception;

public class ValidationException extends ShortenerException {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
