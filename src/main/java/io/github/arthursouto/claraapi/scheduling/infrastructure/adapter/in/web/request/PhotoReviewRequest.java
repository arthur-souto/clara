package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.request;

import jakarta.validation.constraints.NotNull;

public record PhotoReviewRequest(@NotNull Boolean approved) {
}
