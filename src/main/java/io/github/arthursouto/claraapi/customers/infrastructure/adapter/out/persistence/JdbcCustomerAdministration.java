package io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.shared.infrastructure.adapter.out.persistence.Sql;
import java.util.StringJoiner;
import java.util.Map;
import java.util.HashMap;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.customers.application.port.out.CustomerAdministration;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerAccount;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerData;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

public class JdbcCustomerAdministration implements CustomerAdministration {

    private static final String SELECT = """
            select c.id, c.nome, c.telefone, c.endereco, c.teste, c.nao_contatar, (c.chat_id is not null or c.whatsapp_id is not null) as messaged,
                   (select max(m.registrada_em) from movimentacao m join instalacao i on i.id = m.instalacao_id
                     where i.cliente_id = c.id and (c.chat_id is not null or c.whatsapp_id is not null)) as last_message,
                   (select count(*) from instalacao i where i.cliente_id = c.id) as installations
              from cliente c""";

    private final JdbcClient jdbc;

    public JdbcCustomerAdministration(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<CustomerAccount> list() {
        return jdbc.sql(SELECT + " order by lower(c.nome), c.id").query(JdbcCustomerAdministration::account).list();
    }

    @Override
    public PageResult<CustomerAccount> search(String text, boolean onlyMessaged, boolean onlyTest, PageQuery page) {
        StringJoiner where = new StringJoiner(" and ", " where ", "").setEmptyValue("");
        Map<String, Object> params = new HashMap<>();
        if (!text.isEmpty()) {
            where.add("(c.nome ilike :text or c.telefone ilike :text or c.endereco ilike :text)");
            params.put("text", Sql.contains(text));
        }
        if (onlyMessaged) {
            where.add("(c.chat_id is not null or c.whatsapp_id is not null)");
        }
        if (onlyTest) {
            where.add("c.teste");
        }
        long total = jdbc.sql("select count(*) from cliente c" + where).params(params).query(Long.class).single();
        params.put("size", page.size());
        params.put("offset", page.offset());
        List<CustomerAccount> items = jdbc
                .sql(SELECT + where + " order by lower(c.nome), c.id limit :size offset :offset")
                .params(params)
                .query(JdbcCustomerAdministration::account)
                .list();
        return PageResult.of(items, total, page);
    }

    @Override
    public Optional<CustomerAccount> findById(long id) {
        return jdbc.sql(SELECT + " where c.id = :id")
                .param("id", id)
                .query(JdbcCustomerAdministration::account)
                .optional();
    }

    @Override
    public Optional<CustomerAccount> findByPhone(String phone) {
        return jdbc.sql(SELECT + " where c.telefone = :phone")
                .param("phone", phone)
                .query(JdbcCustomerAdministration::account)
                .optional();
    }

    @Override
    public long insert(CustomerData data) {
        try {
            return statement("""
                    insert into cliente (nome, telefone, endereco, teste, nao_contatar)
                    values (:name, :phone, :address, :test, :blocked) returning id""", data)
                    .query(Long.class)
                    .single();
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("This phone is already in use");
        }
    }

    @Override
    public void update(long id, CustomerData data) {
        try {
            statement("""
                    update cliente set nome = :name, telefone = :phone, endereco = :address, teste = :test,
                           nao_contatar = :blocked
                     where id = :id""", data)
                    .param("id", id)
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("This phone is already in use");
        }
    }

    @Override
    public void delete(long id) {
        // History rows (movimentacao) go with their installation; the rest has to be removed here, in order.
        List.of(
                        "delete from mensagem_processada where (canal, chat_id) in ("
                                + "select 'TELEGRAM', chat_id from cliente where id = :id and chat_id is not null "
                                + "union select 'WHATSAPP', cast(whatsapp_id as bigint) from cliente "
                                + "where id = :id and whatsapp_id is not null)",
                        "delete from resposta where instalacao_id in (select id from instalacao where cliente_id = :id)",
                        "delete from instalacao where cliente_id = :id",
                        "delete from cliente where id = :id")
                .forEach(sql -> jdbc.sql(sql).param("id", id).update());
    }

    private JdbcClient.StatementSpec statement(String sql, CustomerData data) {
        return jdbc.sql(sql)
                .param("name", data.name())
                .param("phone", data.phone())
                .param("address", data.address())
                .param("test", data.testCustomer())
                .param("blocked", data.doNotContact());
    }

    private static CustomerAccount account(ResultSet row, int number) throws SQLException {
        Timestamp last = row.getTimestamp("last_message");
        return new CustomerAccount(
                row.getLong("id"),
                row.getString("nome"),
                row.getString("telefone"),
                row.getString("endereco"),
                row.getBoolean("teste"),
                row.getBoolean("nao_contatar"),
                row.getBoolean("messaged"),
                last == null ? null : last.toInstant(),
                row.getInt("installations"));
    }
}
