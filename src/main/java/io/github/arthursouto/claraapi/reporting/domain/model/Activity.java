package io.github.arthursouto.claraapi.reporting.domain.model;

import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import java.time.Instant;

/** One movement of an installation, as shown to the company. */
public record Activity(long number, String customerName, Movement movement, Instant at) {
}
