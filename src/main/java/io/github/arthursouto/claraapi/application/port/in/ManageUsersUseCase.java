package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.ImportResult;
import io.github.arthursouto.claraapi.domain.model.UserAccount;
import io.github.arthursouto.claraapi.domain.model.UserData;
import java.util.List;
import java.util.UUID;

/** Every method takes who is asking, and refuses anyone who is not an active administrator. */
public interface ManageUsersUseCase {

    List<UserAccount> list(UUID actor);

    UserAccount create(UUID actor, UserData data);

    UserAccount update(UUID actor, UUID id, UserData data);

    void delete(UUID actor, UUID id);

    byte[] export(UUID actor);

    ImportResult importFile(UUID actor, byte[] file);
}
