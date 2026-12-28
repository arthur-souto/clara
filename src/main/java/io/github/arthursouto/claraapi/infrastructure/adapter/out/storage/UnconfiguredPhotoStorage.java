package io.github.arthursouto.claraapi.infrastructure.adapter.out.storage;

import io.github.arthursouto.claraapi.application.port.out.PhotoStorage;
import io.github.arthursouto.claraapi.domain.exceptions.StorageUnavailableException;
import io.github.arthursouto.claraapi.domain.model.ProfilePhoto;
import java.util.Optional;

/** Used while there are no storage credentials: the rest of the application works, photos do not. */
public class UnconfiguredPhotoStorage implements PhotoStorage {

    @Override
    public void put(String key, ProfilePhoto photo) {
        throw new StorageUnavailableException();
    }

    @Override
    public Optional<byte[]> get(String key) {
        throw new StorageUnavailableException();
    }

    @Override
    public void discard(String key) {
        // Nothing was ever stored.
    }
}
