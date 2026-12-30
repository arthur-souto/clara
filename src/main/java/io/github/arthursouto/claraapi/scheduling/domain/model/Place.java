package io.github.arthursouto.claraapi.scheduling.domain.model;

/** What the customer said about where they are; either part may be missing. */
public record Place(Double latitude, Double longitude, String landmark) {
}
