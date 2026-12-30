package io.github.arthursouto.claraapi.scheduling.domain.model;

/** How an appointment ended up, as the company reads it. */
public enum AppointmentOutcome {
    CONFIRMED,
    RESCHEDULE_REQUESTED,
    CANCELLATION_REQUESTED,
    IN_SERVICE,
    NO_ANSWER,
    PENDING;

    /** A reschedule request is stored as "in service" until the bot can reschedule on its own. */
    public static AppointmentOutcome of(InstallationStatus status, boolean askedToReschedule) {
        return switch (status) {
            case CONFIRMED -> CONFIRMED;
            case RESCHEDULE_REQUESTED -> RESCHEDULE_REQUESTED;
            case CANCELLATION_REQUESTED -> CANCELLATION_REQUESTED;
            case IN_SERVICE -> askedToReschedule ? RESCHEDULE_REQUESTED : IN_SERVICE;
            case NO_ANSWER -> NO_ANSWER;
            case PENDING -> PENDING;
        };
    }
}
