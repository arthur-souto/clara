package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.domain.model.User;
import org.springframework.jdbc.core.simple.JdbcClient;
import java.util.Optional;

public class JdbcUserRepository implements UserRepository {

    private final JdbcClient jdbc;

    public JdbcUserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jdbc.sql("select id, nome, email, senha_hash from usuario where email = :email")
                .param("email", email)
                .query((row, number) -> new User(
                        row.getLong("id"), row.getString("nome"), row.getString("email"), row.getString("senha_hash")))
                .optional();
    }

    @Override
    public Optional<User> findById(long id) {
        return jdbc.sql("select id, nome, email, senha_hash from usuario where id = :id")
                .param("id", id)
                .query((row, number) -> new User(
                        row.getLong("id"), row.getString("nome"), row.getString("email"), row.getString("senha_hash")))
                .optional();
    }

    @Override
    public boolean isEmpty() {
        return !jdbc.sql("select exists (select 1 from usuario)").query(Boolean.class).single();
    }

    @Override
    public void add(String name, String email, String passwordHash) {
        jdbc.sql("insert into usuario (nome, email, senha_hash) values (:name, :email, :hash)")
                .param("name", name)
                .param("email", email)
                .param("hash", passwordHash)
                .update();
    }
}
