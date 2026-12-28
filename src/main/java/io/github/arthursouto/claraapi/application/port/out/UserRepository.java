package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.User;
import io.github.arthursouto.claraapi.domain.model.StoredPhoto;
import java.util.Optional;

public interface UserRepository {

    Optional<User> findByEmail(String email);

    Optional<User> findById(long id);

    boolean isEmpty();

    void add(String name, String email, String passwordHash);

    void update(long id, String name, String email);

    Optional<StoredPhoto> findPhoto(long id);

    /** {@code null} removes the reference. */
    void setPhoto(long id, StoredPhoto photo);
}
