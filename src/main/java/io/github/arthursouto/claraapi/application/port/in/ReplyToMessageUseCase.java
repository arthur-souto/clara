package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.IncomingMessage;

public interface ReplyToMessageUseCase {

    void reply(IncomingMessage message);
}
