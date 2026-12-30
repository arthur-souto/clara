package io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(max = 72) String currentPassword) {

    @Override
    public String toString() {
        return "UpdateProfileRequest[]";
    }
}
