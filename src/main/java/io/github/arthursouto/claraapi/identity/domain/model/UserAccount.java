package io.github.arthursouto.claraapi.identity.domain.model;

import java.time.Instant;
import java.util.UUID;

/** An account as an administrator sees it: never with the password. */
public record UserAccount(
        UUID id, String name, String email, boolean admin, boolean testUser, boolean active, Instant createdAt) {
}
