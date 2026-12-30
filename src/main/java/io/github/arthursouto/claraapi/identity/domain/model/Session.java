package io.github.arthursouto.claraapi.identity.domain.model;

import java.time.Duration;

public record Session(AccessToken accessToken, String refreshToken, Duration refreshExpiresIn) {

    @Override
    public String toString() {
        return "Session[refreshExpiresIn=" + refreshExpiresIn + "]";
    }
}
