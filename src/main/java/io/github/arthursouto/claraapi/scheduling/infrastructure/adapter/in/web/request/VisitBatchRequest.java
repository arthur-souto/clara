package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.request;

import io.github.arthursouto.claraapi.scheduling.domain.model.VisitResult;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record VisitBatchRequest(@NotEmpty Set<Long> numbers, VisitResult result) {
}
