package io.github.arthursouto.claraapi.messaging.application.port.in;

import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;

public interface FindInvitationUseCase {

    /** The invitation of the appointment with this number. */
    InvitationCode find(long number);
}
