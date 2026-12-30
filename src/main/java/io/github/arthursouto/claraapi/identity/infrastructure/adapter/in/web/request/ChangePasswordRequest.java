package io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank @Size(max = 72) String currentPassword,
        @NotBlank @Size(max = 72) String newPassword) {

    @Override
    public String toString() {
        return "ChangePasswordRequest[]";
    }
}
