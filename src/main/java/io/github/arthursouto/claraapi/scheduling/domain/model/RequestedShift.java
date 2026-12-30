package io.github.arthursouto.claraapi.scheduling.domain.model;

import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import java.util.Locale;
import java.util.Optional;

/** Reads the shift a customer typed. */
public final class RequestedShift {

    private RequestedShift() {
    }

    public static Optional<Shift> from(MessageText text) {
        return Optional.ofNullable(switch (text.value().strip().toLowerCase(Locale.ROOT)) {
            case "1", "manhã", "manha", "de manhã", "de manha", "pela manhã" -> Shift.MORNING;
            case "2", "tarde", "de tarde", "à tarde", "a tarde" -> Shift.AFTERNOON;
            default -> null;
        });
    }
}
