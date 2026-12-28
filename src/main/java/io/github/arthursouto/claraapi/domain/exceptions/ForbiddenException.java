package io.github.arthursouto.claraapi.domain.exceptions;

public class ForbiddenException extends DomainException {

    public ForbiddenException() {
        super("Only administrators can do this");
    }
}
