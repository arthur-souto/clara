package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.mapper;

import io.github.arthursouto.claraapi.domain.model.ChatId;
import io.github.arthursouto.claraapi.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.MessageText;
import io.github.arthursouto.claraapi.infrastructure.adapter.in.web.dto.TelegramMessageDto;
import io.github.arthursouto.claraapi.infrastructure.adapter.in.web.request.TelegramUpdateRequest;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TelegramUpdateMapper {

    private static final Pattern START_COMMAND = Pattern.compile("/start (\\S+)");

    private TelegramUpdateMapper() {
    }

    public static Optional<IncomingMessage> toIncomingMessage(TelegramUpdateRequest update) {
        TelegramMessageDto message = update.message();
        if (update.updateId() == null || message == null || message.chat() == null || message.text() == null) {
            return Optional.empty();
        }
        return Optional.of(new IncomingMessage(
                update.updateId(), new ChatId(message.chat().id()), new MessageText(message.text())));
    }

    public static Optional<InvitationCode> toInvitationCode(IncomingMessage message) {
        Matcher matcher = START_COMMAND.matcher(message.text().value());
        return matcher.matches() ? Optional.of(new InvitationCode(matcher.group(1))) : Optional.empty();
    }
}
