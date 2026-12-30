package io.github.arthursouto.claraapi.messaging.domain.model;

import io.github.arthursouto.claraapi.scheduling.domain.model.Location;
public record IncomingMessage(String messageId, ChatId chatId, MessageText text, Location location, String photoId) {

    public IncomingMessage(String messageId, ChatId chatId, MessageText text) {
        this(messageId, chatId, text, null, null);
    }

    public IncomingMessage(String messageId, ChatId chatId, MessageText text, Location location) {
        this(messageId, chatId, text, location, null);
    }
}
