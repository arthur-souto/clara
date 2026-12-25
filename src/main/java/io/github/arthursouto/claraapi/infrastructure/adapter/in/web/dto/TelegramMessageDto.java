package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.dto;

public record TelegramMessageDto(TelegramChatDto chat, String text) {
}
