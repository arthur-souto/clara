package io.github.arthursouto.claraapi.scheduling.domain.model;

import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import java.time.LocalDate;

public record CustomerAnswer(Type type, String reason, LocalDate newDate, Shift newShift) {

    public enum Type {
        CONFIRMED,
        RESCHEDULED,
        CANCELLED
    }

    public static CustomerAnswer confirmed() {
        return new CustomerAnswer(Type.CONFIRMED, null, null, null);
    }

    public static CustomerAnswer rescheduled(Reschedule reschedule, MessageText reason) {
        return new CustomerAnswer(Type.RESCHEDULED, reason.value(), reschedule.date(), reschedule.shift());
    }

    public static CustomerAnswer cancelled(MessageText reason) {
        return new CustomerAnswer(Type.CANCELLED, reason.value(), null, null);
    }
}
