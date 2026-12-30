package io.github.arthursouto.claraapi.scheduling.domain.model;

/** The answers about the place; null where the customer did not say. */
public record Checklist(
        Boolean adultPresent, Boolean powerOutlet, Boolean access, PhotoStatus photo, boolean unanswered,
        Boolean addressRight, String newAddress,
        boolean changeRequested) {

    public static final Checklist NONE = new Checklist(null, null, null, null, false, null, null, false);

    /** A change to the visit left unfinished, a known problem, a photo nobody approved, or questions the customer was asked and did not answer. */
    public boolean blocked() {
        return unanswered
                || changeRequested
                || Boolean.FALSE.equals(addressRight)
                || Boolean.FALSE.equals(adultPresent)
                || Boolean.FALSE.equals(powerOutlet)
                || Boolean.FALSE.equals(access)
                || photo == PhotoStatus.PENDING
                || photo == PhotoStatus.REJECTED;
    }
}
