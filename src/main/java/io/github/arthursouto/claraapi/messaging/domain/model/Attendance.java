package io.github.arthursouto.claraapi.messaging.domain.model;

import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import java.time.Instant;
import java.time.LocalDate;

/**
 * A customer the bot handed over to a person, with what is needed to continue the conversation.
 *
 * @param subject     the question the bot could not understand the answer to
 * @param lastMessage what the customer wrote last; null when nothing was kept
 */
public record Attendance(
        long number,
        String customerName,
        String phone,
        String address,
        LocalDate date,
        Shift shift,
        Subject subject,
        Instant since,
        String lastMessage,
        long messages) {

    public enum Subject {
        CONFIRMATION,
        NEW_DAY,
        NEW_SHIFT,
        OTHER
    }
}
