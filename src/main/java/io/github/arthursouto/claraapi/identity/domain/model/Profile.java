package io.github.arthursouto.claraapi.identity.domain.model;

import java.util.UUID;

/** What the user sees about their own account. */
public record Profile(UUID id, String name, String email, boolean hasPhoto, boolean admin) {
}
