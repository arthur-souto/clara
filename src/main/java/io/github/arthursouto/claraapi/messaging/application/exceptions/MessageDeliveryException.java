package io.github.arthursouto.claraapi.messaging.application.exceptions;

import io.github.arthursouto.claraapi.shared.application.exceptions.ApplicationException;
public class MessageDeliveryException extends ApplicationException {

    public MessageDeliveryException(String message) {
        super(message);
    }
}
