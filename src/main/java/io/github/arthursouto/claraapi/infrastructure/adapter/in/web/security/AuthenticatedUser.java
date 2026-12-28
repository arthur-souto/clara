package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.security;

/** The signed-in user, as read from the token: no database query is needed. */
public record AuthenticatedUser(long id, String name, String email) {
}
