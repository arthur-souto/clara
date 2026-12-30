package io.github.arthursouto.claraapi.identity.application.port.in;

import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.identity.domain.model.ImportResult;
import io.github.arthursouto.claraapi.identity.domain.model.UserAccount;
import io.github.arthursouto.claraapi.identity.domain.model.UserData;
import java.util.List;
import java.util.UUID;

/** Every method takes who is asking, and refuses anyone who is not an active administrator. */
public interface ManageUsersUseCase {

    /** By name or e-mail; a blank text means all. */
    PageResult<UserAccount> list(UUID actor, String text, boolean onlyTest, PageQuery page);

    UserAccount create(UUID actor, UserData data);

    UserAccount update(UUID actor, UUID id, UserData data);

    void delete(UUID actor, UUID id);

    byte[] export(UUID actor);

    ImportResult importFile(UUID actor, byte[] file);
}
