package io.github.arthursouto.claraapi.identity.application.port.out;

import io.github.arthursouto.claraapi.identity.domain.model.ProfilePhoto;
import java.util.Optional;

/** Keeps the image files. Failures are reported as {@code StorageUnavailableException}. */
public interface PhotoStorage {

    void put(String key, ProfilePhoto photo);

    Optional<byte[]> get(String key);

    /** Removes a file that nothing points to any more. Never fails: the worst case is a leftover file. */
    void discard(String key);
}
