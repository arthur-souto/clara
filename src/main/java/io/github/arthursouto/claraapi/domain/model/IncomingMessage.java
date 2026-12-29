package io.github.arthursouto.claraapi.domain.model;

public record IncomingMessage(String messageId, ChatId chatId, MessageText text, Location location, String photoId) {

    public IncomingMessage(String messageId, ChatId chatId, MessageText text) {
        this(messageId, chatId, text, null, null);
    }

    public IncomingMessage(String messageId, ChatId chatId, MessageText text, Location location) {
        this(messageId, chatId, text, location, null);
    }
}
