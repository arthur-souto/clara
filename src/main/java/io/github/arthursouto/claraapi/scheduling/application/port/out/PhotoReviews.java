package io.github.arthursouto.claraapi.scheduling.application.port.out;

import java.util.Optional;

public interface PhotoReviews {

    Optional<String> photoOf(long appointment);

    /** False when the appointment has no photo. */
    boolean review(long appointment, boolean approved);
}
