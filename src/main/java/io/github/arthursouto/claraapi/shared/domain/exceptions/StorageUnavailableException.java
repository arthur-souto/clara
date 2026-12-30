package io.github.arthursouto.claraapi.shared.domain.exceptions;

public class StorageUnavailableException extends DomainException {

    public StorageUnavailableException() {
        super("The image storage is not available");
    }
}
