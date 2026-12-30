package io.github.arthursouto.claraapi.messaging.domain.model;

import io.github.arthursouto.claraapi.messaging.domain.exceptions.InvalidChatIdException;

/** A conversation on a channel: the chat number on Telegram, the digits of the {@code wa_id} on WhatsApp. */
public record ChatId(Channel channel, long value) {

    public ChatId(long value) {
        this(Channel.TELEGRAM, value);
    }

    public ChatId {
        if (channel == null) {
            throw new InvalidChatIdException("Chat channel is required");
        }
        if (value == 0) {
            throw new InvalidChatIdException("Chat id must not be zero");
        }
    }
}
