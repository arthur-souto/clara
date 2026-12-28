package io.github.arthursouto.claraapi.domain.exceptions;

/** Unknown, expired, revoked or already used; which one is not said (HTTP 401). */
public class InvalidRefreshTokenException extends DomainException {

    public InvalidRefreshTokenException() {
        super("Sign in again");
    }
}
