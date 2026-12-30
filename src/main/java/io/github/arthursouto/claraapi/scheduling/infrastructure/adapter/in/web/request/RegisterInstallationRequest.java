package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.request;

import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RegisterInstallationRequest(
        @NotBlank @Size(max = 120) String customerName,
        @NotBlank @Size(max = 20) String phone,
        @NotBlank @Size(max = 255) String address,
        @NotNull LocalDate date,
        @NotNull Shift shift) {
}
