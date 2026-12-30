package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.simple.JdbcClient;
import java.util.Optional;
import io.github.arthursouto.claraapi.scheduling.application.port.out.PhotoReviews;

public class JdbcPhotoReviews implements PhotoReviews {

    private final JdbcClient jdbc;

    public JdbcPhotoReviews(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<String> photoOf(long appointment) {
        return jdbc.sql("select foto_id from instalacao where id = :id and foto_id is not null")
                .param("id", appointment)
                .query(String.class)
                .optional();
    }

    @Override
    public boolean review(long appointment, boolean approved) {
        return jdbc.sql("update instalacao set foto_situacao = :status where id = :id and foto_id is not null")
                .param("status", approved ? "APROVADA" : "REPROVADA")
                .param("id", appointment)
                .update() == 1;
    }
}
