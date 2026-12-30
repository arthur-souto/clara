package io.github.arthursouto.claraapi.identity.domain.exceptions;

import io.github.arthursouto.claraapi.shared.domain.exceptions.DomainException;
/** The e-mail or the password is wrong; which one is not said (HTTP 401). */
public class InvalidCredentialsException extends DomainException {

    public InvalidCredentialsException() {
        super("Invalid e-mail or password");
    }
}
