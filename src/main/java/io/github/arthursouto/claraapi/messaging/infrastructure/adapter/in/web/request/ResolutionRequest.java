package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.request;

import io.github.arthursouto.claraapi.messaging.domain.model.Resolution;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;

import java.time.LocalDate;

public record ResolutionRequest(Resolution.Type resolution, String note, LocalDate newDate, Shift newShift) {
}
