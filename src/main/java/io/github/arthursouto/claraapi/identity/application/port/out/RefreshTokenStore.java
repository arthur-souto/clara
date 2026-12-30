package io.github.arthursouto.claraapi.identity.application.port.out;

import io.github.arthursouto.claraapi.identity.domain.model.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenStore {

    void add(UUID userId, UUID session, String tokenHash, Instant expiresAt);

    Optional<RefreshToken> findByHash(String tokenHash);

    /** Marks it as used, only if nobody did before; returns whether this call did. */
    boolean markUsed(long id, Instant at);

    void revoke(UUID session, Instant at);

    /** Ends every session of a user. */
    void revokeAll(UUID userId, Instant at);

    void deleteExpired(UUID userId, Instant now);
}
