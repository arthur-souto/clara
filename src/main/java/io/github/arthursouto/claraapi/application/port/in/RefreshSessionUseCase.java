package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.Session;

public interface RefreshSessionUseCase {

    /** Trades a refresh token for new ones; the one given stops working. */
    Session refresh(String refreshToken);
}
