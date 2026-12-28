package io.github.arthursouto.claraapi.domain.model;

import java.time.LocalDate;

/** Which appointment a conversation is about. */
public record ConversationSession(long appointment, String customerName, String phone, LocalDate date, Shift shift) {
}
