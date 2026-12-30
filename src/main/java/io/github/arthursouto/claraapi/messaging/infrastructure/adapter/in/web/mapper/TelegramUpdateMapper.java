package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.mapper;

import io.github.arthursouto.claraapi.scheduling.domain.model.Location;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.dto.TelegramMessageDto;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.request.TelegramUpdateRequest;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TelegramUpdateMapper {

    private static final Pattern START_COMMAND = Pattern.compile("/start (\\S+)");

    private TelegramUpdateMapper() {
    }

    public static Optional<IncomingMessage> toIncomingMessage(TelegramUpdateRequest update) {
        TelegramMessageDto message = update.message();
        if (update.updateId() == null || message == null || message.chat() == null) {
            return Optional.empty();
        }
        var location = message.location();
        if (location != null && location.latitude() != null && location.longitude() != null) {
            return Optional.of(new IncomingMessage(
                    String.valueOf(update.updateId()), new ChatId(message.chat().id()), new MessageText("(localização)"),
                    new Location(location.latitude(), location.longitude())));
        }
        var photo = message.photo();
        if (photo != null && !photo.isEmpty() && photo.getLast().fileId() != null) {
            return Optional.of(new IncomingMessage(
                    String.valueOf(update.updateId()), new ChatId(message.chat().id()), new MessageText("(foto)"),
                    null, photo.getLast().fileId()));
        }
        if (message.text() == null) {
            return Optional.empty();
        }
        return Optional.of(new IncomingMessage(
                String.valueOf(update.updateId()), new ChatId(message.chat().id()), new MessageText(message.text())));
    }

    public static Optional<InvitationCode> toInvitationCode(IncomingMessage message) {
        Matcher matcher = START_COMMAND.matcher(message.text().value());
        return matcher.matches() ? Optional.of(new InvitationCode(matcher.group(1))) : Optional.empty();
    }
}
