package io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.shared.infrastructure.adapter.out.persistence.Sql;
import java.util.StringJoiner;
import java.util.Optional;
import java.util.Map;
import java.util.HashMap;
import java.sql.SQLException;
import java.sql.ResultSet;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.identity.application.port.out.UserAdministration;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.identity.domain.model.UserAccount;
import io.github.arthursouto.claraapi.identity.domain.model.UserData;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import java.sql.Types;
import java.util.List;
import java.util.UUID;

public class JdbcUserAdministration implements UserAdministration {

    private final JdbcClient jdbc;

    public JdbcUserAdministration(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static final String SELECT = """
            select id, nome, email, administrador, teste, ativo, criado_em
              from usuario""";
    private static final String ORDER = " order by lower(nome), email";

    @Override
    public List<UserAccount> list() {
        return jdbc.sql(SELECT + ORDER).query(JdbcUserAdministration::account).list();
    }

    @Override
    public PageResult<UserAccount> search(String text, boolean onlyTest, PageQuery page) {
        StringJoiner where = new StringJoiner(" and ", " where ", "").setEmptyValue("");
        Map<String, Object> params = new HashMap<>();
        if (!text.isEmpty()) {
            where.add("(nome ilike :text or email ilike :text)");
            params.put("text", Sql.contains(text));
        }
        if (onlyTest) {
            where.add("teste");
        }
        long total = jdbc.sql("select count(*) from usuario" + where).params(params).query(Long.class).single();
        params.put("size", page.size());
        params.put("offset", page.offset());
        List<UserAccount> items = jdbc.sql(SELECT + where + ORDER + " limit :size offset :offset")
                .params(params)
                .query(JdbcUserAdministration::account)
                .list();
        return PageResult.of(items, total, page);
    }

    @Override
    public Optional<UserAccount> findById(UUID id) {
        return jdbc.sql(SELECT + " where id = :id")
                .param("id", id)
                .query(JdbcUserAdministration::account)
                .optional();
    }

    private static UserAccount account(ResultSet row, int number) throws SQLException {
        return new UserAccount(
                row.getObject("id", UUID.class),
                row.getString("nome"),
                row.getString("email"),
                row.getBoolean("administrador"),
                row.getBoolean("teste"),
                row.getBoolean("ativo"),
                row.getTimestamp("criado_em").toInstant());
    }

    @Override
    public void lockAdministrators() {
        jdbc.sql("select id from usuario where administrador order by id for update").query(UUID.class).list();
    }

    @Override
    public UUID insert(UserData data, String passwordHash) {
        UUID id = UUID.randomUUID();
        try {
            statement("""
                    insert into usuario (id, nome, email, senha_hash, administrador, teste, ativo)
                    values (:id, :name, :email, :hash, :admin, :test, :active)""", id, data)
                    .param("hash", passwordHash)
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("This e-mail is already in use");
        }
        return id;
    }

    @Override
    public void update(UUID id, UserData data, String passwordHash) {
        try {
            statement("""
                    update usuario set nome = :name, email = :email, administrador = :admin, teste = :test,
                           ativo = :active, senha_hash = coalesce(:hash, senha_hash)
                     where id = :id""", id, data)
                    .param("hash", passwordHash, Types.VARCHAR)
                    .update();
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("This e-mail is already in use");
        }
    }

    @Override
    public void delete(UUID id) {
        jdbc.sql("delete from usuario where id = :id").param("id", id).update();
    }

    private JdbcClient.StatementSpec statement(String sql, UUID id, UserData data) {
        return jdbc.sql(sql)
                .param("id", id)
                .param("name", data.name())
                .param("email", data.email())
                .param("admin", data.admin())
                .param("test", data.testUser())
                .param("active", data.active());
    }
}
