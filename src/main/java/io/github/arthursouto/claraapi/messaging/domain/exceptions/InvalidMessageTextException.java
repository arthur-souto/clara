package io.github.arthursouto.claraapi.messaging.domain.exceptions;

import io.github.arthursouto.claraapi.shared.domain.exceptions.DomainException;
public class InvalidMessageTextException extends DomainException {

    public InvalidMessageTextException(String message) {
        super(message);
    }
}
