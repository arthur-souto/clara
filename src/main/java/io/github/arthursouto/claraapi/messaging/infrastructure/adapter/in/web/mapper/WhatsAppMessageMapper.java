package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.mapper;

import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.scheduling.domain.model.Location;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.request.WhatsAppWebhookRequest;
import io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.channel.ChannelPhotoSource;

import java.util.Optional;

public final class WhatsAppMessageMapper {

    private WhatsAppMessageMapper() {
    }

    public static Optional<IncomingMessage> toIncomingMessage(WhatsAppWebhookRequest.Message message) {
        // Without a phone number there is nobody to recognize nor to answer.
        if (message.id() == null || message.from() == null || !message.from().matches("[1-9]\\d{7,17}")) {
            return Optional.empty();
        }
        ChatId chat = new ChatId(Channel.WHATSAPP, Long.parseLong(message.from()));
        var location = message.location();
        if (location != null && location.latitude() != null && location.longitude() != null) {
            return Optional.of(new IncomingMessage(message.id(), chat, new MessageText("(localização)"),
                    new Location(location.latitude(), location.longitude())));
        }
        if (message.image() != null && message.image().id() != null) {
            return Optional.of(new IncomingMessage(message.id(), chat, new MessageText("(foto)"), null,
                    ChannelPhotoSource.WHATSAPP_PREFIX + message.image().id()));
        }
        return text(message)
                .filter(text -> !text.isBlank())
                // A text beyond the limit is cut, so that it is not delivered again and again.
                .map(text -> new IncomingMessage(message.id(), chat,
                        new MessageText(text.substring(0, Math.min(text.length(), MessageText.MAX_LENGTH)))));
    }

    private static Optional<String> text(WhatsAppWebhookRequest.Message message) {
        if (message.text() != null) {
            return Optional.ofNullable(message.text().body());
        }
        if (message.button() != null) {
            return Optional.ofNullable(message.button().payload());
        }
        return Optional.ofNullable(message.interactive())
                .map(choice -> choice.buttonReply() != null ? choice.buttonReply() : choice.listReply())
                .map(WhatsAppWebhookRequest.Reply::id);
    }
}
