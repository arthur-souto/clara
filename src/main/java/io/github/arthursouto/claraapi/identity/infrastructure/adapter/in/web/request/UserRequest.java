package io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.request;

import io.github.arthursouto.claraapi.identity.domain.model.UserData;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 254) String email,
        boolean admin,
        boolean testUser,
        boolean active,
        @Size(max = 72) String password) {

    public UserData toData() {
        return new UserData(name, email, admin, testUser, active, password);
    }

    @Override
    public String toString() {
        return "UserRequest[]";
    }
}
