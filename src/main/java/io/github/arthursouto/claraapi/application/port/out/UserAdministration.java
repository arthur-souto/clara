package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.UserAccount;
import io.github.arthursouto.claraapi.domain.model.UserData;
import java.util.List;
import java.util.UUID;

public interface UserAdministration {

    List<UserAccount> list();

    /** Blocks other changes to administrators until the transaction ends. */
    void lockAdministrators();

    UUID insert(UserData data, String passwordHash);

    /** A {@code null} hash keeps the current password. */
    void update(UUID id, UserData data, String passwordHash);

    void delete(UUID id);
}
