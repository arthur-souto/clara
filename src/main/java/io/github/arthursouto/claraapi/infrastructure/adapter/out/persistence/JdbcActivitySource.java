package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.application.port.out.ActivitySource;
import io.github.arthursouto.claraapi.domain.model.Activity;
import io.github.arthursouto.claraapi.domain.model.Movement;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.Arrays;
import java.util.List;

public class JdbcActivitySource implements ActivitySource {

    private static final String QUERY = """
            select i.id, c.nome, m.tipo, m.registrada_em
              from movimentacao m
              join instalacao i on i.id = m.instalacao_id
              join cliente c on c.id = i.cliente_id
             order by m.id desc
             limit :limit""";

    private final JdbcClient jdbc;

    public JdbcActivitySource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Activity> findRecent(int limit) {
        return jdbc.sql(QUERY)
                .param("limit", limit)
                .query((row, number) -> new Activity(
                        row.getLong("id"),
                        row.getString("nome"),
                        toMovement(row.getString("tipo")),
                        row.getTimestamp("registrada_em").toInstant()))
                .list();
    }

    private static Movement toMovement(String column) {
        return Arrays.stream(Movement.values())
                .filter(movement -> ConversationColumns.of(movement).equals(column))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unknown movement: " + column));
    }
}
