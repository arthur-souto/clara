package io.github.arthursouto.claraapi.identity.domain.model;

import java.time.Duration;

public record AccessToken(String value, Duration expiresIn) {

    @Override
    public String toString() {
        return "AccessToken[expiresIn=" + expiresIn + "]";
    }
}
