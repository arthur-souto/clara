package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.application.port.out.AttendanceQueue;
import io.github.arthursouto.claraapi.domain.model.Attendance;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.PageQuery;
import io.github.arthursouto.claraapi.domain.model.PageResult;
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
             order by i.data, i.turno, i.id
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

    private static Attendance.Subject subject(String step) {
        return switch (step) {
            case "AGUARDANDO_NOVA_CONFIRMACAO" -> Attendance.Subject.CONFIRMATION;
            case "AGUARDANDO_DIA_NOVAMENTE" -> Attendance.Subject.NEW_DAY;
            case "AGUARDANDO_TURNO_NOVAMENTE" -> Attendance.Subject.NEW_SHIFT;
            case null, default -> Attendance.Subject.OTHER;
        };
    }
}
