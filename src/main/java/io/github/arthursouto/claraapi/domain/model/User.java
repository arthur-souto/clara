package io.github.arthursouto.claraapi.domain.model;

import java.util.UUID;

/** Someone of the company who can sign in. */
public record User(UUID id, String name, String email, String passwordHash) {

    @Override
    public String toString() {
        return "User[id=" + id + "]";
    }
}
