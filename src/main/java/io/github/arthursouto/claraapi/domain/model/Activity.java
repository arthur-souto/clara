package io.github.arthursouto.claraapi.domain.model;

import java.time.Instant;

/** One movement of an installation, as shown to the company. */
public record Activity(long number, String customerName, Movement movement, Instant at) {
}
