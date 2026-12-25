package io.github.arthursouto.claraapi.domain.model;

import io.github.arthursouto.claraapi.domain.exceptions.InvalidChatIdException;

public record ChatId(long value) {

    public ChatId {
        if (value == 0) {
            throw new InvalidChatIdException("Chat id must not be zero");
        }
    }
}
