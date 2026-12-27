package io.github.arthursouto.claraapi.domain.model;

public record IncomingMessage(long updateId, ChatId chatId, MessageText text) {
}
