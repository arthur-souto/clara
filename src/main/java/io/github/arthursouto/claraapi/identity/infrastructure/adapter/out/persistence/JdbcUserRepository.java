package io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.identity.domain.model.StoredPhoto;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import java.sql.Types;
import java.util.UUID;
import java.util.Optional;

public class JdbcUserRepository implements UserRepository {

    private final JdbcClient jdbc;

    public JdbcUserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jdbc.sql("select id, nome, email, senha_hash, administrador, teste, ativo from usuario where email = :email")
                .param("email", email)
                .query((row, number) -> new User(
                        row.getObject("id", UUID.class), row.getString("nome"), row.getString("email"), row.getString("senha_hash"), row.getBoolean("administrador"), row.getBoolean("teste"), row.getBoolean("ativo")))
                .optional();
    }

    @Override
    public Optional<User> findById(UUID id) {
        return jdbc.sql("select id, nome, email, senha_hash, administrador, teste, ativo from usuario where id = :id")
                .param("id", id)
                .query((row, number) -> new User(
                        row.getObject("id", UUID.class), row.getString("nome"), row.getString("email"), row.getString("senha_hash"), row.getBoolean("administrador"), row.getBoolean("teste"), row.getBoolean("ativo")))
                .optional();
    }

    @Override
    public boolean isEmpty() {
        return !jdbc.sql("select exists (select 1 from usuario)").query(Boolean.class).single();
    }

    @Override
    public void add(String name, String email, String passwordHash) {
        jdbc.sql("insert into usuario (nome, email, senha_hash, administrador) values (:name, :email, :hash, true)")
                .param("name", name)
                .param("email", email)
                .param("hash", passwordHash)
                .update();
    }

    @Override
    public void update(UUID id, String name, String email) {
        try {
            jdbc.sql("update usuario set nome = :name, email = :email where id = :id")
                    .param("id", id)
                    .param("name", name)
                    .param("email", email)
                    .update();
        } catch (DuplicateKeyException exception) {
            // Someone took the address between the check and this statement.
            throw new ConflictException("This e-mail is already in use");
        }
    }

    @Override
    public void updatePassword(UUID id, String passwordHash) {
        jdbc.sql("update usuario set senha_hash = :hash where id = :id")
                .param("id", id)
                .param("hash", passwordHash)
                .update();
    }

    @Override
    public Optional<StoredPhoto> findPhoto(UUID id) {
        return jdbc.sql("select foto_chave, foto_tipo from usuario where id = :id and foto_chave is not null")
                .param("id", id)
                .query((row, number) -> new StoredPhoto(row.getString("foto_chave"), row.getString("foto_tipo")))
                .optional();
    }

    @Override
    public void setPhoto(UUID id, StoredPhoto photo) {
        jdbc.sql("update usuario set foto_chave = :key, foto_tipo = :type where id = :id")
                .param("id", id)
                .param("key", photo == null ? null : photo.key(), Types.VARCHAR)
                .param("type", photo == null ? null : photo.contentType(), Types.VARCHAR)
                .update();
    }
}
