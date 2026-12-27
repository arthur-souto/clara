package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.application.port.out.ReportSource;
import io.github.arthursouto.claraapi.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.domain.model.ReportEntry;
import io.github.arthursouto.claraapi.domain.model.Shift;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;

public class JdbcReportSource implements ReportSource {

    private static final String QUERY = """
            select i.id, c.nome, c.telefone, c.endereco, i.data, i.turno, i.status,
                   r.novo_dia, r.novo_turno, r.motivo,
                   exists (select 1 from movimentacao m
                            where m.instalacao_id = i.id and m.tipo = 'PEDIDO_REAGENDAMENTO') as reagendamento,
                   coalesce(r.respondida_em,
                            (select max(m.registrada_em) from movimentacao m
                              where m.instalacao_id = i.id
                                and m.tipo in ('PEDIDO_REAGENDAMENTO', 'ENCAMINHADO_ATENDENTE'))) as respondida_em
              from instalacao i
              join cliente c on c.id = i.cliente_id
              left join lateral (select * from resposta
                                  where instalacao_id = i.id
                                  order by id desc limit 1) r on true
             where (cast(:from as date) is null or i.data >= cast(:from as date))
               and (cast(:to as date) is null or i.data <= cast(:to as date))
             order by i.data, i.turno, c.nome, i.id""";

    private final JdbcClient jdbc;

    public JdbcReportSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ReportEntry> findBetween(LocalDate from, LocalDate to) {
        return jdbc.sql(QUERY)
                .param("from", from, Types.DATE)
                .param("to", to, Types.DATE)
                .query((row, number) -> toEntry(row))
                .list();
    }

    private static ReportEntry toEntry(ResultSet row) throws SQLException {
        Date newDate = row.getDate("novo_dia");
        Timestamp answeredAt = row.getTimestamp("respondida_em");
        return new ReportEntry(
                row.getLong("id"),
                row.getString("nome"),
                row.getString("telefone"),
                row.getString("endereco"),
                row.getDate("data").toLocalDate(),
                ConversationColumns.toShift(row.getString("turno")),
                AppointmentOutcome.of(
                        ConversationColumns.toStatus(row.getString("status")), row.getBoolean("reagendamento")),
                newDate == null ? null : newDate.toLocalDate(),
                ConversationColumns.toShift(row.getString("novo_turno")),
                row.getString("motivo"),
                answeredAt == null ? null : answeredAt.toInstant());
    }
}
