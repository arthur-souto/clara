package io.github.arthursouto.claraapi.messaging.application.port.out;

import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;

import java.util.Optional;

public interface InvitationSource {

    Optional<InvitationCode> findByNumber(long number);
}
