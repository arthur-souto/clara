package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.AccessToken;
import io.github.arthursouto.claraapi.domain.model.User;

public interface TokenIssuer {

    AccessToken issue(User user);
}
