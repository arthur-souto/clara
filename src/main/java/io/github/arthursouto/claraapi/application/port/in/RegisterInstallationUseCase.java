package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.NewInstallation;

public interface RegisterInstallationUseCase {

    InvitationCode register(NewInstallation installation);
}
