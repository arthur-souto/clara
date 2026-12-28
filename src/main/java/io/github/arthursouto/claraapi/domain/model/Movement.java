package io.github.arthursouto.claraapi.domain.model;

/** What happened to an installation; each one is kept in its history. */
public enum Movement {
    REGISTERED,
    CONVERSATION_STARTED,
    LINK_REOPENED,
    SELECTED,
    CONFIRMED,
    RESCHEDULE_REQUESTED,
    DAY_CHOSEN,
    SHIFT_CHOSEN,
    RESCHEDULED,
    REASON_REQUESTED,
    REASON_REPEATED,
    CANCELLED,
    NOT_UNDERSTOOD,
    FORWARDED_TO_ATTENDANT,
    CONFIRMATION_SENT,
    REMINDER_SENT,
    NO_ANSWER_MARKED,
    LOCATION_RECEIVED,
    LANDMARK_RECEIVED,
    LOCATION_SKIPPED
}
