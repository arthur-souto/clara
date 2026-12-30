package io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.security;

import java.util.UUID;

/** The signed-in user, as read from the token: no database query is needed. */
public record AuthenticatedUser(UUID id, String name, String email) {
}
