package io.github.arthursouto.claraapi.identity.application.usecase;

import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ForbiddenException;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import java.util.UUID;

/** Who may use the administration area. */
public final class Administrators {

    private Administrators() {
    }

    public static User require(UserRepository users, UUID actor) {
        return users.findById(actor)
                .filter(user -> user.admin() && user.active())
                .orElseThrow(ForbiddenException::new);
    }
}
