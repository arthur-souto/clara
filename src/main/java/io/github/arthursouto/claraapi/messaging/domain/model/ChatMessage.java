package io.github.arthursouto.claraapi.messaging.domain.model;

import io.github.arthursouto.claraapi.scheduling.domain.model.Location;
import java.time.Instant;

/**
 * One message of a scheduling session.
 *
 * @param id        0 until it is kept
 * @param delivered false when the channel refused what the company sent
 */
public record ChatMessage(
        long id,
        Channel channel,
        boolean fromCompany,
        String text,
        Location location,
        String photoId,
        boolean delivered,
        Instant at) {
}
