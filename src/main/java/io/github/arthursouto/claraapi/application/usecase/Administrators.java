package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.domain.exceptions.ForbiddenException;
import io.github.arthursouto.claraapi.domain.model.User;
import java.util.UUID;

/** Who may use the administration area. */
final class Administrators {

    private Administrators() {
    }

    static User require(UserRepository users, UUID actor) {
        return users.findById(actor)
                .filter(user -> user.admin() && user.active())
                .orElseThrow(ForbiddenException::new);
    }
}
