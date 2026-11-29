package com.shortener.core.exception;

public class ClickLimitExceededException extends ShortenerException {
    private static final long serialVersionUID = 1L;

    public ClickLimitExceededException(String code, int limit) {
        super("Лимит переходов (" + limit + ") по ссылке \"" + code + "\" исчерпан. "
                + "Владелец может увеличить его командой edit.");
    }
}
