package io.github.arthursouto.claraapi.scheduling.domain.model;

import java.time.LocalDate;

/** The new date the customer is asking for; the shift is null until they choose it. */
public record Reschedule(LocalDate date, Shift shift) {
}
