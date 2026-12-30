package io.github.arthursouto.claraapi.messaging.domain.model;

import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import java.time.LocalDate;

/** Which appointment a conversation is about. */
public record ConversationSession(long appointment, String customerName, String phone, LocalDate date, Shift shift) {
}
