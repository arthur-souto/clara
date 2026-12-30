package io.github.arthursouto.claraapi.shared.domain.exceptions;

public class ForbiddenException extends DomainException {

    public ForbiddenException() {
        super("Only administrators can do this");
    }
}
