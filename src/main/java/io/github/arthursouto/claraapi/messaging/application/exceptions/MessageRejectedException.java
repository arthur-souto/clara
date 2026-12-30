package io.github.arthursouto.claraapi.messaging.application.exceptions;

import io.github.arthursouto.claraapi.shared.application.exceptions.ApplicationException;
public class MessageRejectedException extends ApplicationException {

    public MessageRejectedException(String message) {
        super(message);
    }
}
