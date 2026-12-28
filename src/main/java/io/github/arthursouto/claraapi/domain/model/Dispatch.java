package io.github.arthursouto.claraapi.domain.model;

/** What the technician should do about a visit. */
public enum Dispatch {
    GO,
    CALL,
    STAY;

    public static Dispatch of(AppointmentOutcome outcome) {
        return switch (outcome) {
            case CONFIRMED -> GO;
            case PENDING, NO_ANSWER, IN_SERVICE -> CALL;
            case RESCHEDULE_REQUESTED, CANCELLATION_REQUESTED -> STAY;
        };
    }
}
