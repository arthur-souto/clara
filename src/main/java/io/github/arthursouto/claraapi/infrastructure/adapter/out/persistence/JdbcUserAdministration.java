package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.application.port.out.UserAdministration;
import io.github.arthursouto.claraapi.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.domain.model.UserAccount;
import io.github.arthursouto.claraapi.domain.model.UserData;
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

    @Override
    public List<UserAccount> list() {
        return jdbc.sql("""
                        select id, nome, email, administrador, teste, ativo, criado_em
                          from usuario order by lower(nome), email""")
                .query((row, number) -> new UserAccount(
                        row.getObject("id", UUID.class),
                        row.getString("nome"),
                        row.getString("email"),
                        row.getBoolean("administrador"),
                        row.getBoolean("teste"),
                        row.getBoolean("ativo"),
                        row.getTimestamp("criado_em").toInstant()))
                .list();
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
