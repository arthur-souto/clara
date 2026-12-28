package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.InvitationCode;

import java.util.Optional;

public interface InvitationSource {

    Optional<InvitationCode> findByNumber(long number);
}
