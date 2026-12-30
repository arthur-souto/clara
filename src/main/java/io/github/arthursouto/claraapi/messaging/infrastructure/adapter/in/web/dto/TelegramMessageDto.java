package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.dto;

import java.util.List;

public record TelegramMessageDto(
        TelegramChatDto chat, String text, TelegramLocationDto location, List<TelegramPhotoDto> photo) {

    public TelegramMessageDto(TelegramChatDto chat, String text) {
        this(chat, text, null, null);
    }
}
