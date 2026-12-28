package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.dto;

public record TelegramMessageDto(TelegramChatDto chat, String text, TelegramLocationDto location) {

    public TelegramMessageDto(TelegramChatDto chat, String text) {
        this(chat, text, null);
    }
}
