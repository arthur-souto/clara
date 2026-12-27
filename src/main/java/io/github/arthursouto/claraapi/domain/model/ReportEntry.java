package io.github.arthursouto.claraapi.domain.model;

import java.time.Instant;
import java.time.LocalDate;

/** One appointment in the report; the fields after the outcome are null while there is nothing to show. */
public record ReportEntry(
        long number,
        String customerName,
        String phone,
        String address,
        LocalDate date,
        Shift shift,
        AppointmentOutcome outcome,
        LocalDate newDate,
        Shift newShift,
        String reason,
        Instant answeredAt) {
}
