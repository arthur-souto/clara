package io.github.arthursouto.claraapi.scheduling.domain.exceptions;

import io.github.arthursouto.claraapi.shared.domain.exceptions.DomainException;
public class InvalidInstallationException extends DomainException {

    public InvalidInstallationException(String message) {
        super(message);
    }
}
