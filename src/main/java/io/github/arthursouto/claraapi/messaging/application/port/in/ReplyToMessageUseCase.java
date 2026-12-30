package io.github.arthursouto.claraapi.messaging.application.port.in;

import io.github.arthursouto.claraapi.messaging.domain.model.IncomingMessage;

public interface ReplyToMessageUseCase {

    void reply(IncomingMessage message);
}
