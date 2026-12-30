package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.response;

import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatMessage;
import io.github.arthursouto.claraapi.scheduling.domain.model.Location;
import java.time.Instant;

public record ChatMessageResponse(
        long id, Channel channel, boolean fromCompany, String text, Location location, boolean photo,
        boolean delivered, Instant at) {

    public static ChatMessageResponse of(ChatMessage message) {
        return new ChatMessageResponse(message.id(), message.channel(), message.fromCompany(), message.text(),
                message.location(), message.photoId() != null, message.delivered(), message.at());
    }
}
