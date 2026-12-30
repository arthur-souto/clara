package io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.identity.application.port.out.RefreshTokenStore;
import io.github.arthursouto.claraapi.identity.domain.model.RefreshToken;
import org.springframework.jdbc.core.simple.JdbcClient;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public class JdbcRefreshTokenStore implements RefreshTokenStore {

    private final JdbcClient jdbc;

    public JdbcRefreshTokenStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(UUID userId, UUID session, String tokenHash, Instant expiresAt) {
        jdbc.sql("""
                        insert into refresh_token (usuario_id, sessao, token_hash, expira_em)
                        values (:user, :session, :hash, :expires)""")
                .param("user", userId)
                .param("session", session)
                .param("hash", tokenHash)
                .param("expires", Timestamp.from(expiresAt))
                .update();
    }

    @Override
    public Optional<RefreshToken> findByHash(String tokenHash) {
        return jdbc.sql("""
                        select id, usuario_id, sessao, expira_em, usado_em, revogado_em
                          from refresh_token where token_hash = :hash""")
                .param("hash", tokenHash)
                .query((row, number) -> new RefreshToken(
                        row.getLong("id"),
                        row.getObject("usuario_id", UUID.class),
                        row.getObject("sessao", UUID.class),
                        row.getTimestamp("expira_em").toInstant(),
                        row.getTimestamp("usado_em") != null,
                        row.getTimestamp("revogado_em") != null))
                .optional();
    }

    @Override
    public boolean markUsed(long id, Instant at) {
        return jdbc.sql("""
                        update refresh_token set usado_em = :at
                         where id = :id and usado_em is null and revogado_em is null""")
                .param("at", Timestamp.from(at))
                .param("id", id)
                .update() == 1;
    }

    @Override
    public void revoke(UUID session, Instant at) {
        jdbc.sql("update refresh_token set revogado_em = :at where sessao = :session and revogado_em is null")
                .param("at", Timestamp.from(at))
                .param("session", session)
                .update();
    }

    @Override
    public void revokeAll(UUID userId, Instant at) {
        jdbc.sql("update refresh_token set revogado_em = :at where usuario_id = :user and revogado_em is null")
                .param("at", Timestamp.from(at))
                .param("user", userId)
                .update();
    }

    @Override
    public void deleteExpired(UUID userId, Instant now) {
        jdbc.sql("delete from refresh_token where usuario_id = :user and expira_em <= :now")
                .param("user", userId)
                .param("now", Timestamp.from(now))
                .update();
    }
}
