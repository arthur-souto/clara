package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.messaging.application.port.out.ConfirmationSchedule;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

public class JdbcConfirmationSchedule implements ConfirmationSchedule {

    private static final String UNANSWERED = """
             i.status = 'PENDENTE'
             and i.etapa in ('AGUARDANDO_CONFIRMACAO', 'AGUARDANDO_NOVA_CONFIRMACAO')""";

    private static final String REACHABLE = """
            select i.codigo_convite from instalacao i join cliente c on c.id = i.cliente_id
             where c.chat_id is not null and not c.nao_contatar and\s""";

    private static final String NOT_ASKED = """
             i.status = 'PENDENTE'
             and i.etapa in ('NAO_INICIADA', 'AGUARDANDO_CONFIRMACAO', 'AGUARDANDO_NOVA_CONFIRMACAO')
             and i.confirmacao_enviada_em is null""";

    private final JdbcClient jdbc;

    public JdbcConfirmationSchedule(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<InvitationCode> toConfirm(LocalDate today) {
        return codes(jdbc.sql(REACHABLE + NOT_ASKED
                        + " and i.data between :today and :tomorrow order by i.data, i.turno, i.id")
                .param("today", today)
                .param("tomorrow", today.plusDays(1)));
    }

    @Override
    public boolean claimConfirmation(InvitationCode code, LocalDate today, Instant at) {
        // Busy: another one of this customer is in the middle of an answer or already asked and waiting.
        return jdbc.sql("update instalacao i set confirmacao_enviada_em = :at where i.codigo_convite = :code and "
                        + NOT_ASKED + " " + """
                         and not exists (select 1 from instalacao o
                              where o.cliente_id = i.cliente_id and o.id <> i.id
                                and o.status = 'PENDENTE' and o.data >= :today and o.etapa <> 'FINALIZADA'
                                and (o.confirmacao_enviada_em is not null or o.etapa not in
                                    ('NAO_INICIADA', 'AGUARDANDO_CONFIRMACAO', 'AGUARDANDO_NOVA_CONFIRMACAO')))""")
                .param("at", at.atOffset(ZoneOffset.UTC))
                .param("code", code.value())
                .param("today", today)
                .update() == 1;
    }

    @Override
    public List<InvitationCode> toRemind(LocalDate today, Instant askedBefore) {
        return codes(jdbc.sql(REACHABLE + UNANSWERED + " " + """
                         and i.data >= :today and i.lembrete_enviado_em is null
                         and i.confirmacao_enviada_em <= :before
                         order by i.data, i.turno, i.id""")
                .param("today", today)
                .param("before", askedBefore.atOffset(ZoneOffset.UTC)));
    }

    @Override
    public boolean claimReminder(InvitationCode code, Instant at) {
        return jdbc.sql("update instalacao i set lembrete_enviado_em = :at where i.codigo_convite = :code and "
                        + UNANSWERED + " and i.lembrete_enviado_em is null")
                .param("at", at.atOffset(ZoneOffset.UTC))
                .param("code", code.value())
                .update() == 1;
    }

    @Override
    public List<InvitationCode> toGiveUp(Instant remindedBefore) {
        return codes(jdbc.sql("select i.codigo_convite from instalacao i where " + UNANSWERED
                        + " and i.lembrete_enviado_em <= :before order by i.id")
                .param("before", remindedBefore.atOffset(ZoneOffset.UTC)));
    }

    private static List<InvitationCode> codes(JdbcClient.StatementSpec query) {
        return query.query(String.class).list().stream().map(InvitationCode::new).toList();
    }
}
