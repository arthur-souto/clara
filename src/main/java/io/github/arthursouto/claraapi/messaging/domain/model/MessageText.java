package io.github.arthursouto.claraapi.messaging.domain.model;

import io.github.arthursouto.claraapi.messaging.domain.exceptions.InvalidMessageTextException;

public record MessageText(String value) {

    public static final int MAX_LENGTH = 4096;

    public MessageText {
        // The database cannot store the NUL character, and Telegram would keep redelivering the update.
        value = value == null ? null : value.replace("\0", "");
        if (value == null || value.isBlank()) {
            throw new InvalidMessageTextException("Message text must not be empty");
        }
        if (value.length() > MAX_LENGTH) {
            throw new InvalidMessageTextException("Message text must not exceed " + MAX_LENGTH + " characters");
        }
    }
}
