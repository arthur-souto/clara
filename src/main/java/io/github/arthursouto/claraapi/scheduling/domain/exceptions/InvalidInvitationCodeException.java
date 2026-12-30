package io.github.arthursouto.claraapi.scheduling.domain.exceptions;

import io.github.arthursouto.claraapi.shared.domain.exceptions.DomainException;
public class InvalidInvitationCodeException extends DomainException {

    public InvalidInvitationCodeException(String message) {
        super(message);
    }
}
