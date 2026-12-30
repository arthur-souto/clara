package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.messaging.application.port.out.InvitationSource;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.Optional;

public class JdbcInvitationSource implements InvitationSource {

    private final JdbcClient jdbc;

    public JdbcInvitationSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<InvitationCode> findByNumber(long number) {
        return jdbc.sql("select codigo_convite from instalacao where id = :id")
                .param("id", number)
                .query((row, index) -> new InvitationCode(row.getString("codigo_convite")))
                .optional();
    }
}
