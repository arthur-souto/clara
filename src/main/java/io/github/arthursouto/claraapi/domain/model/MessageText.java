package io.github.arthursouto.claraapi.domain.model;

import io.github.arthursouto.claraapi.domain.exceptions.InvalidMessageTextException;

public record MessageText(String value) {

    public static final int MAX_LENGTH = 4096;

    public MessageText {
        if (value == null || value.isBlank()) {
            throw new InvalidMessageTextException("Message text must not be empty");
        }
        if (value.length() > MAX_LENGTH) {
            throw new InvalidMessageTextException("Message text must not exceed " + MAX_LENGTH + " characters");
        }
    }
}
