package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.InvitationCode;

public interface FindInvitationUseCase {

    /** The invitation of the appointment with this number. */
    InvitationCode find(long number);
}
