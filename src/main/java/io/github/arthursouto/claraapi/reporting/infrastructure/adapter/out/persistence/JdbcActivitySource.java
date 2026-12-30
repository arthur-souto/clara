package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.ConversationColumns;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.reporting.application.port.out.ActivitySource;
import io.github.arthursouto.claraapi.reporting.domain.model.Activity;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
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
             limit :size offset :offset""";

    private final JdbcClient jdbc;

    public JdbcActivitySource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResult<Activity> findRecent(PageQuery page) {
        long total = jdbc.sql("select count(*) from movimentacao").query(Long.class).single();
        List<Activity> items = jdbc.sql(QUERY)
                .param("size", page.size())
                .param("offset", page.offset())
                .query((row, number) -> new Activity(
                        row.getLong("id"),
                        row.getString("nome"),
                        toMovement(row.getString("tipo")),
                        row.getTimestamp("registrada_em").toInstant()))
                .list();
        return PageResult.of(items, total, page);
    }

    private static Movement toMovement(String column) {
        return Arrays.stream(Movement.values())
                .filter(movement -> ConversationColumns.of(movement).equals(column))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unknown movement: " + column));
    }
}
