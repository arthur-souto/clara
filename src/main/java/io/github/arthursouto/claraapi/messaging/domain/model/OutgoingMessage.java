package io.github.arthursouto.claraapi.messaging.domain.model;

public record OutgoingMessage(ChatId chatId, MessageText text) {
}
