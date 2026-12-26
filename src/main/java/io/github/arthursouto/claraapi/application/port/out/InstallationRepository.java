package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.Installation;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;

import java.util.Optional;

public interface InstallationRepository {

    Optional<Installation> findByCode(InvitationCode code);

    void save(Installation installation);
}
