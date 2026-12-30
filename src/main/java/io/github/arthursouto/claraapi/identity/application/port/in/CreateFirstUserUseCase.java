package io.github.arthursouto.claraapi.identity.application.port.in;

public interface CreateFirstUserUseCase {

    /** Creates the user only while there is none; returns whether it did. */
    boolean createIfNone(String name, String email, String password);
}
