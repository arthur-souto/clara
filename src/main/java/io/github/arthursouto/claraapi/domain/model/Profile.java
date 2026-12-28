package io.github.arthursouto.claraapi.domain.model;

/** What the user sees about their own account. */
public record Profile(long id, String name, String email, boolean hasPhoto) {
}
