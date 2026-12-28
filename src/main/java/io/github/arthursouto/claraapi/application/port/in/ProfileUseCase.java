package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.Profile;
import io.github.arthursouto.claraapi.domain.model.ProfilePhoto;
import java.util.UUID;
import java.util.Optional;

public interface ProfileUseCase {

    Profile find(UUID userId);

    /** Changing the e-mail, which is used to sign in, requires the current password. */
    Profile update(UUID userId, String name, String email, String currentPassword);

    Optional<ProfilePhoto> photo(UUID userId);

    void changePhoto(UUID userId, byte[] content);

    void removePhoto(UUID userId);
}
