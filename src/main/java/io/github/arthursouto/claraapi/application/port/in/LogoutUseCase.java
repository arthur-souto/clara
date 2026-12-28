package io.github.arthursouto.claraapi.application.port.in;

public interface LogoutUseCase {

    /** Ends the session of this refresh token; an unknown token is ignored. */
    void logout(String refreshToken);
}
