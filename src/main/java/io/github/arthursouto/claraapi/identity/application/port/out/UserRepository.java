package io.github.arthursouto.claraapi.identity.application.port.out;

import io.github.arthursouto.claraapi.identity.domain.model.User;
import io.github.arthursouto.claraapi.identity.domain.model.StoredPhoto;
import java.util.UUID;
import java.util.Optional;

public interface UserRepository {

    Optional<User> findByEmail(String email);

    Optional<User> findById(UUID id);

    boolean isEmpty();

    /** Creates the first account, an administrator. */
    void add(String name, String email, String passwordHash);

    void update(UUID id, String name, String email);

    void updatePassword(UUID id, String passwordHash);

    Optional<StoredPhoto> findPhoto(UUID id);

    /** {@code null} removes the reference. */
    void setPhoto(UUID id, StoredPhoto photo);
}
