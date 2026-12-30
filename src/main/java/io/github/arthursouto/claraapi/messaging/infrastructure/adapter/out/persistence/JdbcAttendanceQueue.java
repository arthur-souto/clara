package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.ConversationColumns;
import io.github.arthursouto.claraapi.messaging.application.port.out.AttendanceQueue;
import io.github.arthursouto.claraapi.messaging.domain.model.Attendance;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.AttendanceContact;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

public class JdbcAttendanceQueue implements AttendanceQueue {

    // The bot asks twice: the step of the last "not understood" says which question it was.
    private static final String QUERY = """
            select i.id, c.nome, c.telefone, c.endereco, i.data, i.turno,
                   (select m.etapa from movimentacao m
                     where m.instalacao_id = i.id and m.tipo = 'NAO_ENTENDIDO'
                     order by m.id desc limit 1) as pergunta,
                   (select max(m.registrada_em) from movimentacao m
                     where m.instalacao_id = i.id and m.tipo = 'ENCAMINHADO_ATENDENTE') as desde,
                   (select g.texto from mensagem g
                     where g.instalacao_id = i.id and not g.enviada_pela_empresa
                     order by g.criada_em desc, g.id desc limit 1) as ultima,
                   (select count(*) from mensagem g where g.instalacao_id = i.id) as mensagens
              from instalacao i
              join cliente c on c.id = i.cliente_id
             where i.status = 'EM_ATENDIMENTO'
             order by i.data < current_date, i.data, i.turno, i.id
             limit :size offset :offset""";

    private final JdbcClient jdbc;

    public JdbcAttendanceQueue(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResult<Attendance> waiting(PageQuery page) {
        long total = jdbc.sql("select count(*) from instalacao where status = 'EM_ATENDIMENTO'")
                .query(Long.class)
                .single();
        List<Attendance> items = jdbc.sql(QUERY)
                .param("size", page.size())
                .param("offset", page.offset())
                .query((row, number) -> {
                    Timestamp since = row.getTimestamp("desde");
                    return new Attendance(
                            row.getLong("id"),
                            row.getString("nome"),
                            row.getString("telefone"),
                            row.getString("endereco"),
                            row.getDate("data").toLocalDate(),
                            ConversationColumns.toShift(row.getString("turno")),
                            subject(row.getString("pergunta")),
                            since == null ? null : since.toInstant(),
                            row.getString("ultima"),
                            row.getLong("mensagens"));
                })
                .list();
        return PageResult.of(items, total, page);
    }

    @Override
    public Optional<InvitationCode> lockWaiting(long number) {
        return jdbc.sql("""
                select codigo_convite from instalacao
                 where id = :id and status = 'EM_ATENDIMENTO' for update""")
                .param("id", number)
                .query(String.class)
                .optional()
                .map(InvitationCode::new);
    }

    @Override
    public Optional<AttendanceContact> contact(long number) {
        // The channel is the one of the last thing the customer wrote in this session.
        return jdbc.sql("""
                select i.codigo_convite, g.canal, g.criada_em,
                       case g.canal when 'WHATSAPP' then c.whatsapp_id else cast(c.chat_id as varchar) end as chat
                  from instalacao i
                  join cliente c on c.id = i.cliente_id
                  join lateral (select canal, criada_em from mensagem
                                 where instalacao_id = i.id and not enviada_pela_empresa
                                 order by criada_em desc, id desc limit 1) g on true
                 where i.id = :id and i.status = 'EM_ATENDIMENTO'""")
                .param("id", number)
                .query((row, index) -> {
                    String chat = row.getString("chat");
                    return Optional.ofNullable(chat == null ? null : new AttendanceContact(
                            new InvitationCode(row.getString("codigo_convite")),
                            new ChatId(Channel.valueOf(row.getString("canal")), Long.parseLong(chat)),
                            row.getTimestamp("criada_em").toInstant()));
                })
                .optional()
                .flatMap(found -> found);
    }

    @Override
    public void markReplied(long number) {
        jdbc.sql("update instalacao set atendente_respondeu_em = now() where id = :id")
                .param("id", number)
                .update();
    }

    private static Attendance.Subject subject(String step) {
        return switch (step) {
            case "AGUARDANDO_NOVA_CONFIRMACAO" -> Attendance.Subject.CONFIRMATION;
            case "AGUARDANDO_DIA_NOVAMENTE" -> Attendance.Subject.NEW_DAY;
            case "AGUARDANDO_TURNO_NOVAMENTE" -> Attendance.Subject.NEW_SHIFT;
            case null, default -> Attendance.Subject.OTHER;
        };
    }
}
