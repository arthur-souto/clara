package io.github.arthursouto.claraapi.identity.application.port.out;

import io.github.arthursouto.claraapi.identity.domain.model.AccessToken;
import io.github.arthursouto.claraapi.identity.domain.model.User;

public interface TokenIssuer {

    AccessToken issue(User user);
}
