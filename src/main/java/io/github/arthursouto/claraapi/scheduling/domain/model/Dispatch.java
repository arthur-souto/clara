package io.github.arthursouto.claraapi.scheduling.domain.model;

/** What the technician should do about a visit. */
public enum Dispatch {
    GO,
    CALL,
    STAY;

    /** A confirmed visit with a problem at the place is worth a call before going. */
    public static Dispatch of(AppointmentOutcome outcome, boolean blocked) {
        return switch (outcome) {
            case CONFIRMED -> blocked ? CALL : GO;
            case PENDING, NO_ANSWER, IN_SERVICE -> CALL;
            case RESCHEDULE_REQUESTED, CANCELLATION_REQUESTED -> STAY;
        };
    }
}
