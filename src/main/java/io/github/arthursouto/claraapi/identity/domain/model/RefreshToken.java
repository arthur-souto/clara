package io.github.arthursouto.claraapi.identity.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * A stored refresh token; only its hash is kept. All tokens that come from the same sign-in share the
 * {@code session} and the expiry date.
 */
public record RefreshToken(long id, UUID userId, UUID session, Instant expiresAt, boolean used, boolean revoked) {
}
