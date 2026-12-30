package io.github.arthursouto.claraapi.customers.application.port.out;

public interface AddressReviews {

    /** False when the appointment has no address waiting to be checked. */
    boolean review(long appointment, boolean useNew);
}
