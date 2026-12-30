package io.github.arthursouto.claraapi.scheduling.domain.model;

import java.time.LocalDate;
import java.util.Optional;

/** What the company still has to do about an appointment, in order of urgency. */
public enum FollowUp {
    /** Asked to cancel or to move a confirmed visit, and did not finish. */
    FINISH_CHANGE(Priority.HIGH),
    CONFIRM_BY_PHONE(Priority.HIGH),
    HANDLE_CANCELLATION(Priority.HIGH),
    ARRANGE_NEW_DATE(Priority.HIGH),
    RETURN_CONTACT(Priority.HIGH),
    CHASE_ANSWER(Priority.MEDIUM),
    WAIT_FOR_ANSWER(Priority.LOW);

    public enum Priority {
        HIGH,
        MEDIUM,
        LOW
    }

    private final Priority priority;

    FollowUp(Priority priority) {
        this.priority = priority;
    }

    public Priority priority() {
        return priority;
    }

    /** Empty when nothing has to be done. */
    public static Optional<FollowUp> of(AppointmentOutcome outcome, LocalDate date, LocalDate today) {
        return Optional.ofNullable(switch (outcome) {
            case CONFIRMED -> null;
            case CANCELLATION_REQUESTED -> HANDLE_CANCELLATION;
            case RESCHEDULE_REQUESTED -> ARRANGE_NEW_DATE;
            case IN_SERVICE -> RETURN_CONTACT;
            // The bot already asked twice: on the day of the visit somebody has to call.
            case NO_ANSWER -> date.isAfter(today) ? CHASE_ANSWER : CONFIRM_BY_PHONE;
            case PENDING -> pending(date, today);
        });
    }

    private static FollowUp pending(LocalDate date, LocalDate today) {
        if (!date.isAfter(today)) {
            return CONFIRM_BY_PHONE;
        }
        return date.equals(today.plusDays(1)) ? CHASE_ANSWER : WAIT_FOR_ANSWER;
    }
}
