package io.github.arthursouto.claraapi.domain.model;

public record IncomingMessage(long updateId, ChatId chatId, MessageText text, Location location) {

    public IncomingMessage(long updateId, ChatId chatId, MessageText text) {
        this(updateId, chatId, text, null);
    }
}
