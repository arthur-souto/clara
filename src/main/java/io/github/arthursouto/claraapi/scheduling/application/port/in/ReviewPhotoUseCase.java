package io.github.arthursouto.claraapi.scheduling.application.port.in;

import java.util.UUID;

public interface ReviewPhotoUseCase {

    byte[] photo(long appointment);

    /** Only an administrator. */
    void review(UUID actor, long appointment, boolean approved);
}
