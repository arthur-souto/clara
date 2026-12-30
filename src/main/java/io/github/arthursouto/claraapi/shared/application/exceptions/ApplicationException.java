package io.github.arthursouto.claraapi.shared.application.exceptions;

public abstract class ApplicationException extends RuntimeException {

    protected ApplicationException(String message) {
        super(message);
    }
}
