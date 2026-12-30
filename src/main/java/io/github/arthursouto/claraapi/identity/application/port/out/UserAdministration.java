package io.github.arthursouto.claraapi.identity.application.port.out;

import java.util.Optional;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.identity.domain.model.UserAccount;
import io.github.arthursouto.claraapi.identity.domain.model.UserData;
import java.util.List;
import java.util.UUID;

public interface UserAdministration {

    /** Every account, for the spreadsheet. */
    List<UserAccount> list();

    PageResult<UserAccount> search(String text, boolean onlyTest, PageQuery page);

    Optional<UserAccount> findById(UUID id);

    /** Blocks other changes to administrators until the transaction ends. */
    void lockAdministrators();

    UUID insert(UserData data, String passwordHash);

    /** A {@code null} hash keeps the current password. */
    void update(UUID id, UserData data, String passwordHash);

    void delete(UUID id);
}
