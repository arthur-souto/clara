package io.github.arthursouto.claraapi.messaging.application.port.out;

import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;

import java.util.Optional;

public interface MessageSender {

    /** The identifier the channel gave to the message, when it reports on it later. */
    Optional<String> send(OutgoingMessage message);
}
