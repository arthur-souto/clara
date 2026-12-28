package io.github.arthursouto.claraapi.domain.model;

public record IncomingMessage(long updateId, ChatId chatId, MessageText text, Location location, String photoId) {

    public IncomingMessage(long updateId, ChatId chatId, MessageText text) {
        this(updateId, chatId, text, null, null);
    }

    public IncomingMessage(long updateId, ChatId chatId, MessageText text, Location location) {
        this(updateId, chatId, text, location, null);
    }
}
