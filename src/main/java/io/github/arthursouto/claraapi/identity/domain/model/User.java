package io.github.arthursouto.claraapi.identity.domain.model;

import java.util.UUID;

/** Someone of the company who can sign in. */
public record User(
        UUID id, String name, String email, String passwordHash, boolean admin, boolean testUser, boolean active) {

    /** A regular, active account. */
    public User(UUID id, String name, String email, String passwordHash) {
        this(id, name, email, passwordHash, false, false, true);
    }

    @Override
    public String toString() {
        return "User[id=" + id + "]";
    }
}
