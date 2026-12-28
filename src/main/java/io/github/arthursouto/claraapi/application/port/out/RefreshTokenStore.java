package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenStore {

    void add(long userId, UUID session, String tokenHash, Instant expiresAt);

    Optional<RefreshToken> findByHash(String tokenHash);

    /** Marks it as used, only if nobody did before; returns whether this call did. */
    boolean markUsed(long id, Instant at);

    void revoke(UUID session, Instant at);

    void deleteExpired(long userId, Instant now);
}
