package io.github.arthursouto.claraapi.customers.infrastructure.adapter.in.web.request;

import jakarta.validation.constraints.NotNull;

public record AddressReviewRequest(@NotNull Boolean useNew) {
}
