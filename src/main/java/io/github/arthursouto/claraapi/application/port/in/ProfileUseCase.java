package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.Profile;
import io.github.arthursouto.claraapi.domain.model.ProfilePhoto;
import java.util.Optional;

public interface ProfileUseCase {

    Profile find(long userId);

    /** Changing the e-mail, which is used to sign in, requires the current password. */
    Profile update(long userId, String name, String email, String currentPassword);

    Optional<ProfilePhoto> photo(long userId);

    void changePhoto(long userId, byte[] content);

    void removePhoto(long userId);
}
