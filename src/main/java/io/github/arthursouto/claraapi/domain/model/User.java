package io.github.arthursouto.claraapi.domain.model;

/** Someone of the company who can sign in. */
public record User(long id, String name, String email, String passwordHash) {

    @Override
    public String toString() {
        return "User[id=" + id + "]";
    }
}
