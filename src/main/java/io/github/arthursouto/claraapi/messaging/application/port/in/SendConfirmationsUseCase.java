package io.github.arthursouto.claraapi.messaging.application.port.in;

import io.github.arthursouto.claraapi.messaging.domain.model.ConfirmationRun;

public interface SendConfirmationsUseCase {

    /** Sends what is due now: confirmations, reminders and the marking of who did not answer. */
    ConfirmationRun run();
}
