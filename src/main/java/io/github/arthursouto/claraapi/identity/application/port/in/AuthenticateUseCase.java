package io.github.arthursouto.claraapi.identity.application.port.in;

import io.github.arthursouto.claraapi.identity.domain.model.Session;

public interface AuthenticateUseCase {

    Session authenticate(String email, String password);
}
