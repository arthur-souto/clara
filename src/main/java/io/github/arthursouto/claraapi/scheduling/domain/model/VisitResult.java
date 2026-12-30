package io.github.arthursouto.claraapi.scheduling.domain.model;

/** How a visit ended. Everything but DONE is a trip that was wasted. */
public enum VisitResult {
    DONE,
    CUSTOMER_ABSENT,
    SITE_NOT_READY,
    WRONG_ADDRESS,
    OTHER;

    public boolean lost() {
        return this != DONE;
    }
}
