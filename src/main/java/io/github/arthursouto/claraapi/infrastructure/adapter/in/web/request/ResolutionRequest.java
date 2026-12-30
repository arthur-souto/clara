package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.request;

import io.github.arthursouto.claraapi.domain.model.Resolution;
import io.github.arthursouto.claraapi.domain.model.Shift;

import java.time.LocalDate;

public record ResolutionRequest(Resolution.Type resolution, String note, LocalDate newDate, Shift newShift) {
}
