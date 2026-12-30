package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.shared.infrastructure.adapter.out.persistence.Sql;
import io.github.arthursouto.claraapi.scheduling.domain.model.Dispatch;
import io.github.arthursouto.claraapi.scheduling.domain.model.PhotoStatus;
import io.github.arthursouto.claraapi.scheduling.domain.model.Checklist;
import io.github.arthursouto.claraapi.scheduling.domain.model.Place;
import java.time.Instant;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportFilter;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportTracking;
import java.util.EnumMap;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import java.util.StringJoiner;
import java.util.Set;
import java.util.Map;
import java.util.HashMap;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentSearch;
import io.github.arthursouto.claraapi.scheduling.application.port.out.AppointmentSearchSource;
import io.github.arthursouto.claraapi.scheduling.application.port.out.ReportSource;
import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;

public class JdbcReportSource implements ReportSource, AppointmentSearchSource {

    private static final String ASKED_TO_RESCHEDULE = """
            exists (select 1 from movimentacao m
                     where m.instalacao_id = i.id and m.tipo = 'PEDIDO_REAGENDAMENTO')""";

    /** Asked about the place and left something unsaid: still being asked, or gave up. */
    private static final String UNANSWERED = """
            (i.status = 'CONFIRMADA'
             and (i.adulto_presente is null or i.ponto_energia is null or i.acesso_liberado is null)
             and (i.etapa in ('AGUARDANDO_ENDERECO', 'AGUARDANDO_NOVO_ENDERECO', 'AGUARDANDO_LOCALIZACAO', 'AGUARDANDO_REFERENCIA', 'AGUARDANDO_ADULTO',
                              'AGUARDANDO_ENERGIA', 'AGUARDANDO_ACESSO')
                  or exists (select 1 from movimentacao m
                              where m.instalacao_id = i.id and m.tipo = 'CHECKLIST_DISPENSADO')))""";

    /** Confirmed, then asked to cancel or to move, and did not finish saying so. */
    private static final String CHANGING = """
            (i.status = 'CONFIRMADA'
             and i.etapa in ('AGUARDANDO_MOTIVO', 'AGUARDANDO_DIA', 'AGUARDANDO_DIA_NOVAMENTE', 'AGUARDANDO_TURNO',
                             'AGUARDANDO_TURNO_NOVAMENTE', 'AGUARDANDO_MOTIVO_REAGENDAR'))""";

    /** A confirmation on record, and the visit is no longer on. */
    private static final String CHANGED = """
            (i.status in ('REAGENDAMENTO_SOLICITADO', 'CANCELAMENTO_SOLICITADO', 'EM_ATENDIMENTO')
             and exists (select 1 from resposta a where a.instalacao_id = i.id and a.tipo = 'CONFIRMOU'))""";

    private static final String BLOCKED = """
            (i.endereco_confirmado is false or i.adulto_presente is false or i.ponto_energia is false or i.acesso_liberado is false
             or coalesce(i.foto_situacao in ('PENDENTE', 'REPROVADA'), false)
             or """ + " " + UNANSWERED + " or " + CHANGING + ")";

    private static final String SELECT = """
            select i.id, c.nome, c.telefone, c.endereco, i.data, i.turno, i.status,
                   r.novo_dia, r.novo_turno, r.motivo,
                   %s as reagendamento,
                   coalesce(r.respondida_em,
                            (select max(m.registrada_em) from movimentacao m
                              where m.instalacao_id = i.id
                                and m.tipo in ('PEDIDO_REAGENDAMENTO', 'ENCAMINHADO_ATENDENTE'))) as respondida_em,
                   i.reagendada_de,
                   (select n.id from instalacao n where n.reagendada_de = i.id) as reagendada_para,
                   i.confirmacao_enviada_em, i.lembrete_enviado_em,
                   (c.chat_id is not null or c.whatsapp_id is not null) as vinculado, c.teste, i.visita_resultado,
                   c.latitude, c.longitude, c.ponto_referencia,
                   i.adulto_presente, i.ponto_energia, i.acesso_liberado, i.foto_situacao,
                   i.endereco_confirmado, i.endereco_informado,
                   (select count(*) from mensagem g where g.instalacao_id = i.id) as mensagens,
                   %s as sem_resposta,
                   %s as alterando,
                   %s as mudou,
                   (select max(m.registrada_em) from movimentacao m
                     where m.instalacao_id = i.id and m.tipo = 'ATENDIMENTO_CONCLUIDO') as atendida_em
              from instalacao i
              join cliente c on c.id = i.cliente_id
              left join lateral (select * from resposta
                                  where instalacao_id = i.id
                                  order by id desc limit 1) r on true
            """.formatted(ASKED_TO_RESCHEDULE, UNANSWERED, CHANGING, CHANGED);

    private static final String NOT_REPLACED = "not exists (select 1 from instalacao n where n.reagendada_de = i.id)";

    private final JdbcClient jdbc;

    public JdbcReportSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ReportEntry> find(ReportFilter filter, int limit) {
        Map<String, Object> params = new HashMap<>();
        String where = where(filter, params);
        params.put("limit", limit);
        return jdbc.sql(SELECT + where + " order by i.data, i.turno, c.nome, i.id limit :limit")
                .params(params)
                .query((row, number) -> toEntry(row))
                .list();
    }

    @Override
    public PageResult<ReportEntry> search(AppointmentSearch search) {
        Map<String, Object> params = new HashMap<>();
        String where = where(search.filter(), params);
        long total = jdbc.sql("select count(*) from instalacao i join cliente c on c.id = i.cliente_id" + where)
                .params(params)
                .query(Long.class)
                .single();
        params.put("size", search.page().size());
        params.put("offset", search.page().offset());
        List<ReportEntry> items = jdbc
                .sql(SELECT + where + " order by i.data, i.turno, i.id limit :size offset :offset")
                .params(params)
                .query((row, number) -> toEntry(row))
                .list();
        return PageResult.of(items, total, search.page());
    }

    @Override
    public Map<AppointmentOutcome, Long> countByOutcome() {
        Map<AppointmentOutcome, Long> counts = new EnumMap<>(AppointmentOutcome.class);
        jdbc.sql("""
                select status, reagendamento, count(*) as total
                  from (select i.status, i.status = 'EM_ATENDIMENTO' and %s as reagendamento from instalacao i where %s) x
                 group by status, reagendamento""".formatted(ASKED_TO_RESCHEDULE, NOT_REPLACED))
                .query(row -> {
                    AppointmentOutcome outcome = AppointmentOutcome.of(
                            ConversationColumns.toStatus(row.getString("status")), row.getBoolean("reagendamento"));
                    counts.merge(outcome, row.getLong("total"), Long::sum);
                });
        return counts;
    }

    /** Only the conditions in use go into the query, so that the database can pick an index for them. */
    private static String where(ReportFilter search, Map<String, Object> params) {
        StringJoiner where = new StringJoiner(" and ", " where ", " ").setEmptyValue(" ");
        if (search.from() != null) {
            where.add("i.data >= :from");
            params.put("from", search.from());
        }
        if (search.to() != null) {
            where.add("i.data <= :to");
            params.put("to", search.to());
        }
        if (!search.outcomes().isEmpty()) {
            where.add(outcomeCondition(search.outcomes(), "statuses", params));
        }
        if (!search.text().isEmpty()) {
            where.add("(c.nome ilike :text or c.telefone ilike :text or c.endereco ilike :text)");
            // What is typed is searched as it is, not as a pattern.
            params.put("text", Sql.contains(search.text()));
        }
        if (search.shift() != null) {
            where.add("i.turno = :shift");
            params.put("shift", ConversationColumns.of(search.shift()));
        }
        if (search.linked() != null) {
            where.add(search.linked()
                    ? "(c.chat_id is not null or c.whatsapp_id is not null)"
                    : "(c.chat_id is null and c.whatsapp_id is null)");
        }
        if (search.testCustomer() != null) {
            where.add(search.testCustomer() ? "c.teste" : "not c.teste");
        }
        if (search.dispatch() != null) {
            where.add(dispatchCondition(search.dispatch(), params));
        }
        if (search.hideReplaced()) {
            where.add(NOT_REPLACED);
        }
        return where.toString();
    }

    /** The same rule as {@link Dispatch#of}, where the data is. */
    private static String dispatchCondition(Dispatch dispatch, Map<String, Object> params) {
        String confirmed = "i.status = 'CONFIRMADA'";
        return switch (dispatch) {
            case GO -> "(" + confirmed + " and not " + BLOCKED + ")";
            case CALL -> "(" + outcomeCondition(Set.of(AppointmentOutcome.PENDING, AppointmentOutcome.NO_ANSWER,
                    AppointmentOutcome.IN_SERVICE), "toCall", params)
                    + " or (" + confirmed + " and " + BLOCKED + "))";
            case STAY -> outcomeCondition(Set.of(AppointmentOutcome.RESCHEDULE_REQUESTED,
                    AppointmentOutcome.CANCELLATION_REQUESTED), "toStay", params);
        };
    }

    /** The inverse of {@link AppointmentOutcome#of}: an old reschedule request is stored as "in service". */
    private static String outcomeCondition(Set<AppointmentOutcome> outcomes, String name, Map<String, Object> params) {
        String inServiceForReschedule = "i.status = 'EM_ATENDIMENTO' and " + ASKED_TO_RESCHEDULE;
        List<String> statuses = outcomes.stream()
                .map(outcome -> ConversationColumns.of(InstallationStatus.valueOf(outcome.name())))
                .toList();
        params.put(name, statuses);
        String condition = "(i.status in (:" + name + ") and not (" + inServiceForReschedule + "))";
        return outcomes.contains(AppointmentOutcome.RESCHEDULE_REQUESTED)
                ? "(" + condition + " or (" + inServiceForReschedule + "))"
                : condition;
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
                answeredAt == null ? null : answeredAt.toInstant(),
                new ReportTracking(
                        row.getObject("reagendada_de", Long.class),
                        row.getObject("reagendada_para", Long.class),
                        instant(row, "confirmacao_enviada_em"),
                        instant(row, "lembrete_enviado_em"),
                        row.getBoolean("vinculado"),
                        row.getBoolean("teste"),
                        JdbcVisitLedger.result(row.getString("visita_resultado")),
                        place(row),
                        checklist(row),
                        row.getLong("mensagens"),
                        row.getBoolean("mudou"),
                        instant(row, "atendida_em")));
    }

    private static Checklist checklist(ResultSet row) throws SQLException {
        String photo = row.getString("foto_situacao");
        return new Checklist(
                row.getObject("adulto_presente", Boolean.class),
                row.getObject("ponto_energia", Boolean.class),
                row.getObject("acesso_liberado", Boolean.class),
                photo == null ? null : switch (photo) {
                    case "PENDENTE" -> PhotoStatus.PENDING;
                    case "APROVADA" -> PhotoStatus.APPROVED;
                    case "REPROVADA" -> PhotoStatus.REJECTED;
                    default -> throw new IllegalStateException("Unknown photo status: " + photo);
                },
                row.getBoolean("sem_resposta"),
                row.getObject("endereco_confirmado", Boolean.class),
                row.getString("endereco_informado"),
                row.getBoolean("alterando"));
    }

    private static Place place(ResultSet row) throws SQLException {
        Double latitude = row.getObject("latitude", Double.class);
        Double longitude = row.getObject("longitude", Double.class);
        String landmark = row.getString("ponto_referencia");
        return latitude == null && landmark == null ? null : new Place(latitude, longitude, landmark);
    }

    private static Instant instant(ResultSet row, String column) throws SQLException {
        Timestamp value = row.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }
}
