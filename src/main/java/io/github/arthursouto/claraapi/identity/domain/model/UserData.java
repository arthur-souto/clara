package io.github.arthursouto.claraapi.identity.domain.model;

/** What an administrator fills in. A {@code null} password keeps the current one. */
public record UserData(String name, String email, boolean admin, boolean testUser, boolean active, String password) {

    @Override
    public String toString() {
        return "UserData[admin=" + admin + ", testUser=" + testUser + ", active=" + active + "]";
    }
}
