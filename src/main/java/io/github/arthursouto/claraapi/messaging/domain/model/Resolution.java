package io.github.arthursouto.claraapi.messaging.domain.model;

import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;

import java.time.LocalDate;

/** How a person ended a conversation the bot handed over. */
public record Resolution(Type type, String note, LocalDate newDate, Shift newShift) {

    private static final int NOTE_LIMIT = 500;

    public enum Type {
        CONFIRMED,
        CANCELLED,
        RESCHEDULED
    }

    public Resolution {
        if (type == null) {
            throw new BusinessRuleException("Inform how the conversation ended");
        }
        note = note == null || note.isBlank() ? null : note.strip();
        if (note != null && note.length() > NOTE_LIMIT) {
            throw new BusinessRuleException("The reason must not exceed " + NOTE_LIMIT + " characters");
        }
        if (type != Type.CONFIRMED && note == null) {
            throw new BusinessRuleException("Inform the reason");
        }
        if (type == Type.RESCHEDULED && (newDate == null || newShift == null)) {
            throw new BusinessRuleException("Inform the new day and shift");
        }
    }
}
