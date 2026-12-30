package io.github.arthursouto.claraapi.scheduling.domain.model;

import java.time.Instant;

/**
 * What happened around an appointment besides the answer: the reschedule that links it to another one and what
 * the bot sent on its own.
 */
public record ReportTracking(
        Long rescheduledFrom,
        Long rescheduledTo,
        Instant confirmationSentAt,
        Instant reminderSentAt,
        boolean chatLinked,
        boolean testCustomer,
        VisitResult visit,
        Place place,
        Checklist checklist,
        long messages,
        /** Had confirmed, and afterwards called off or moved the visit. */
        boolean changedAfterConfirmation,
        /** When a person ended a conversation the bot had handed over. */
        Instant attendedAt) {

    public ReportTracking(Long rescheduledFrom, Long rescheduledTo, Instant confirmationSentAt, Instant reminderSentAt,
            boolean chatLinked, boolean testCustomer, VisitResult visit, Place place, Checklist checklist,
            long messages, boolean changedAfterConfirmation) {
        this(rescheduledFrom, rescheduledTo, confirmationSentAt, reminderSentAt, chatLinked, testCustomer, visit,
                place, checklist, messages, changedAfterConfirmation, null);
    }

    public static final ReportTracking NONE = new ReportTracking(null, null, null, null, false, false, null, null, Checklist.NONE, 0, false);
}
