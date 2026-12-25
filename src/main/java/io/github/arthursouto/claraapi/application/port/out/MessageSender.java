package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.OutgoingMessage;

public interface MessageSender {

    void send(OutgoingMessage message);
}
