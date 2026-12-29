package io.github.arthursouto.claraapi.infrastructure.logging;

import io.github.arthursouto.claraapi.domain.model.Channel;
import io.github.arthursouto.claraapi.domain.model.ChatId;

public record ChatLog(long chatId) {

    /** A WhatsApp identifier is a phone number: only its last digits go to the logs. */
    public static ChatLog of(ChatId chatId) {
        return new ChatLog(chatId.channel() == Channel.WHATSAPP ? chatId.value() % 10_000 : chatId.value());
    }
}
