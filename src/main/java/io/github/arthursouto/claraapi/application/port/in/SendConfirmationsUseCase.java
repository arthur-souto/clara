package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.ConfirmationRun;

public interface SendConfirmationsUseCase {

    /** Sends what is due now: confirmations, reminders and the marking of who did not answer. */
    ConfirmationRun run();
}
