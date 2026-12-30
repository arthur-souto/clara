package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.scheduling.application.port.out.VisitLedger;
import io.github.arthursouto.claraapi.scheduling.domain.model.Savings;
import io.github.arthursouto.claraapi.scheduling.domain.model.VisitResult;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import org.springframework.jdbc.core.simple.JdbcClient;

public class JdbcVisitLedger implements VisitLedger {

    private static final Map<VisitResult, String> COLUMN = Map.of(
            VisitResult.DONE, "REALIZADA",
            VisitResult.CUSTOMER_ABSENT, "CLIENTE_AUSENTE",
            VisitResult.SITE_NOT_READY, "LOCAL_SEM_CONDICOES",
            VisitResult.WRONG_ADDRESS, "ENDERECO_ERRADO",
            VisitResult.OTHER, "OUTRO");

    private final JdbcClient jdbc;

    public JdbcVisitLedger(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    static String column(VisitResult result) {
        return result == null ? null : COLUMN.get(result);
    }

    static VisitResult result(String column) {
        return column == null ? null : COLUMN.entrySet().stream()
                .filter(entry -> entry.getValue().equals(column))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow();
    }

    @Override
    public Map<Long, LocalDate> datesOf(Set<Long> appointments) {
        Map<Long, LocalDate> dates = new HashMap<>();
        jdbc.sql("select id, data from instalacao where id in (:ids)")
                .param("ids", appointments)
                .query(row -> {
                    dates.put(row.getLong(1), row.getDate(2).toLocalDate());
                });
        return dates;
    }

    // One statement, so the batch is written as a whole.
    @Override
    public void record(Set<Long> appointments, VisitResult result) {
        jdbc.sql("update instalacao set visita_resultado = cast(:result as varchar) where id in (:ids)")
                .param("result", column(result))
                .param("ids", appointments)
                .update();
    }

    @Override
    public Savings between(LocalDate from, LocalDate to) {
        StringJoiner period = new StringJoiner(" and ", " and ", "").setEmptyValue("");
        Map<String, Object> params = new HashMap<>();
        if (from != null) {
            period.add("i.data >= :from");
            params.put("from", from);
        }
        if (to != null) {
            period.add("i.data <= :to");
            params.put("to", to);
        }

        // Called off or moved, and nobody recorded going there. An old reschedule request is "in service".
        long avoided = jdbc.sql("""
                select count(*) from instalacao i
                 where i.visita_resultado is null
                   and (i.status in ('REAGENDAMENTO_SOLICITADO', 'CANCELAMENTO_SOLICITADO')
                        or (i.status = 'EM_ATENDIMENTO' and exists (select 1 from movimentacao m
                             where m.instalacao_id = i.id and m.tipo = 'PEDIDO_REAGENDAMENTO')))""" + period)
                .params(params)
                .query(Long.class)
                .single();

        Map<VisitResult, Long> results = new EnumMap<>(VisitResult.class);
        jdbc.sql("select i.visita_resultado, count(*) from instalacao i where i.visita_resultado is not null"
                        + period + " group by i.visita_resultado")
                .params(params)
                .query(row -> {
                    results.put(result(row.getString(1)), row.getLong(2));
                });

        BigDecimal cost = jdbc.sql("select valor from custo_visita where id = 1")
                .query(BigDecimal.class)
                .optional()
                .orElse(null);
        return new Savings(avoided, results, cost);
    }

    @Override
    public void saveCostPerVisit(BigDecimal cost) {
        jdbc.sql("""
                insert into custo_visita (id, valor) values (1, :cost)
                    on conflict (id) do update set valor = excluded.valor, atualizado_em = now()""")
                .param("cost", cost)
                .update();
    }
}
