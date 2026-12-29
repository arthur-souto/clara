package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.application.port.out.ConversationArchive;
import io.github.arthursouto.claraapi.domain.model.Channel;
import io.github.arthursouto.claraapi.domain.model.ChatMessage;
import io.github.arthursouto.claraapi.domain.model.ConversationSession;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.Location;
import io.github.arthursouto.claraapi.domain.model.PageQuery;
import io.github.arthursouto.claraapi.domain.model.PageResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;

public class JdbcConversationArchive implements ConversationArchive {

    private static final String SELECT = """
            select id, canal, enviada_pela_empresa, texto, latitude, longitude, foto_id, entregue, criada_em
              from mensagem
             where instalacao_id = :appointment""";

    private final JdbcClient jdbc;

    public JdbcConversationArchive(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void keep(InvitationCode session, ChatMessage message) {
        Location location = message.location();
        jdbc.sql("""
                insert into mensagem (instalacao_id, canal, enviada_pela_empresa, texto, latitude, longitude,
                                      foto_id, entregue, criada_em)
                select id, :channel, :fromCompany, :text, :latitude, :longitude, :photo, :delivered, :at
                  from instalacao where codigo_convite = :code""")
                .param("channel", message.channel().name())
                .param("fromCompany", message.fromCompany())
                .param("text", message.text())
                .param("latitude", location == null ? null : location.latitude(), Types.DOUBLE)
                .param("longitude", location == null ? null : location.longitude(), Types.DOUBLE)
                .param("photo", message.photoId(), Types.VARCHAR)
                .param("delivered", message.delivered())
                .param("at", message.at().atOffset(ZoneOffset.UTC))
                .param("code", session.value())
                .update();
    }

    @Override
    public void keep(InvitationCode session, ChatMessage message, String externalId) {
        keep(session, message);
        jdbc.sql("""
                update mensagem set id_externo = :id
                 where id = (select m.id from mensagem m join instalacao i on i.id = m.instalacao_id
                              where i.codigo_convite = :code and m.enviada_pela_empresa
                              order by m.id desc limit 1)""")
                .param("id", externalId)
                .param("code", session.value())
                .update();
    }

    @Override
    public void markUndelivered(Channel channel, String externalId) {
        jdbc.sql("update mensagem set entregue = false where canal = :channel and id_externo = :id")
                .param("channel", channel.name())
                .param("id", externalId)
                .update();
    }

    @Override
    public void keepAttachment(String photoId, byte[] content) {
        jdbc.sql("insert into anexo (foto_id, conteudo) values (:id, :content) on conflict (foto_id) do nothing")
                .param("id", photoId)
                .param("content", content)
                .update();
    }

    @Override
    public Optional<byte[]> attachment(String photoId) {
        return jdbc.sql("select conteudo from anexo where foto_id = :id")
                .param("id", photoId)
                .query((row, number) -> row.getBytes(1))
                .optional();
    }

    @Override
    public Optional<ConversationSession> session(long appointment) {
        return jdbc.sql("""
                select i.id, c.nome, c.telefone, i.data, i.turno
                  from instalacao i join cliente c on c.id = i.cliente_id
                 where i.id = :appointment""")
                .param("appointment", appointment)
                .query((row, number) -> new ConversationSession(
                        row.getLong("id"),
                        row.getString("nome"),
                        row.getString("telefone"),
                        row.getDate("data").toLocalDate(),
                        ConversationColumns.toShift(row.getString("turno"))))
                .optional();
    }

    @Override
    public PageResult<ChatMessage> messages(long appointment, PageQuery page) {
        long total = jdbc.sql("select count(*) from mensagem where instalacao_id = :appointment")
                .param("appointment", appointment)
                .query(Long.class)
                .single();
        List<ChatMessage> items = jdbc.sql(SELECT + " order by criada_em desc, id desc limit :size offset :offset")
                .param("appointment", appointment)
                .param("size", page.size())
                .param("offset", page.offset())
                .query((row, number) -> toMessage(row))
                .list()
                .reversed();
        return PageResult.of(items, total, page);
    }

    @Override
    public Optional<ChatMessage> message(long appointment, long id) {
        return jdbc.sql(SELECT + " and id = :id")
                .param("appointment", appointment)
                .param("id", id)
                .query((row, number) -> toMessage(row))
                .optional();
    }

    @Override
    public List<ChatMessage> latest(long appointment, int limit) {
        return jdbc.sql(SELECT + " order by criada_em desc, id desc limit :limit")
                .param("appointment", appointment)
                .param("limit", limit)
                .query((row, number) -> toMessage(row))
                .list()
                .reversed();
    }

    private static ChatMessage toMessage(ResultSet row) throws SQLException {
        Double latitude = row.getObject("latitude", Double.class);
        Double longitude = row.getObject("longitude", Double.class);
        return new ChatMessage(
                row.getLong("id"),
                Channel.valueOf(row.getString("canal")),
                row.getBoolean("enviada_pela_empresa"),
                row.getString("texto"),
                latitude == null || longitude == null ? null : new Location(latitude, longitude),
                row.getString("foto_id"),
                row.getBoolean("entregue"),
                row.getTimestamp("criada_em").toInstant());
    }
}
