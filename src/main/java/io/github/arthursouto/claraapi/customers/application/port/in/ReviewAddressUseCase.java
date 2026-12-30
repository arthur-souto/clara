package io.github.arthursouto.claraapi.customers.application.port.in;

import java.util.UUID;

public interface ReviewAddressUseCase {

    /** Only an administrator. Either takes the address the customer gave or keeps the registered one. */
    void review(UUID actor, long appointment, boolean useNew);
}
