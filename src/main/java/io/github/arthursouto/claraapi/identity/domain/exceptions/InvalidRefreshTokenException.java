package io.github.arthursouto.claraapi.identity.domain.exceptions;

import io.github.arthursouto.claraapi.shared.domain.exceptions.DomainException;
/** Unknown, expired, revoked or already used; which one is not said (HTTP 401). */
public class InvalidRefreshTokenException extends DomainException {

    public InvalidRefreshTokenException() {
        super("Sign in again");
    }
}
