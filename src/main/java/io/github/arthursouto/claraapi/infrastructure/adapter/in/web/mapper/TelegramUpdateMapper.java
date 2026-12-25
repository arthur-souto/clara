package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.mapper;

import io.github.arthursouto.claraapi.domain.model.ChatId;
import io.github.arthursouto.claraapi.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.domain.model.MessageText;
import io.github.arthursouto.claraapi.infrastructure.adapter.in.web.dto.TelegramMessageDto;
import io.github.arthursouto.claraapi.infrastructure.adapter.in.web.request.TelegramUpdateRequest;

import java.util.Optional;

public final class TelegramUpdateMapper {

    private TelegramUpdateMapper() {
    }

    public static Optional<IncomingMessage> toIncomingMessage(TelegramUpdateRequest update) {
        TelegramMessageDto message = update.message();
        if (message == null || message.chat() == null || message.text() == null) {
            return Optional.empty();
        }
        return Optional.of(new IncomingMessage(new ChatId(message.chat().id()), new MessageText(message.text())));
    }
}
