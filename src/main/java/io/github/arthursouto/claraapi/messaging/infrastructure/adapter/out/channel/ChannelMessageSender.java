package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.channel;

import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.messaging.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;

import java.util.Map;
import java.util.Optional;

/** Sends each message through the channel of its conversation. */
public class ChannelMessageSender implements MessageSender {

    private final Map<Channel, MessageSender> senders;

    public ChannelMessageSender(Map<Channel, MessageSender> senders) {
        this.senders = Map.copyOf(senders);
    }

    @Override
    public Optional<String> send(OutgoingMessage message) {
        MessageSender sender = senders.get(message.chatId().channel());
        if (sender == null) {
            throw new MessageRejectedException(message.chatId().channel() + " is not configured");
        }
        return sender.send(message);
    }
}
