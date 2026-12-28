package io.github.arthursouto.claraapi.infrastructure.adapter.in.web.request;

import jakarta.validation.constraints.NotNull;

public record AddressReviewRequest(@NotNull Boolean useNew) {
}
