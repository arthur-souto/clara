package io.github.arthursouto.claraapi.scheduling.domain.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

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
        Instant answeredAt,
        ReportTracking tracking) {

    public ReportEntry(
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
        this(number, customerName, phone, address, date, shift, outcome, newDate, newShift, reason, answeredAt,
                ReportTracking.NONE);
    }

    /** Empty when nothing has to be done. */
    public Optional<FollowUp> followUp(LocalDate today) {
        return tracking.checklist().changeRequested()
                ? Optional.of(FollowUp.FINISH_CHANGE)
                : FollowUp.of(outcome, date, today);
    }

    /** A reschedule request that already became a new appointment: nothing is left to do about this one. */
    public boolean replaced() {
        return tracking.rescheduledTo() != null;
    }
}
