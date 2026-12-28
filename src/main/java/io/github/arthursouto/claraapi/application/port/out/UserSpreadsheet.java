package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.UserAccount;
import io.github.arthursouto.claraapi.domain.model.UserRow;
import java.util.List;

public interface UserSpreadsheet {

    byte[] write(List<UserAccount> users);

    /** Fails with {@code ImportRejectedException} when the file cannot be understood. */
    List<UserRow> read(byte[] file);
}
