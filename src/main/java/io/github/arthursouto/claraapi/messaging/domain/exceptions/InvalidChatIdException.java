package io.github.arthursouto.claraapi.messaging.domain.exceptions;

import io.github.arthursouto.claraapi.shared.domain.exceptions.DomainException;
public class InvalidChatIdException extends DomainException {

    public InvalidChatIdException(String message) {
        super(message);
    }
}
