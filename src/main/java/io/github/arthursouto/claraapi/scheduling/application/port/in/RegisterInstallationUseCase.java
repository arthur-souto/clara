package io.github.arthursouto.claraapi.scheduling.application.port.in;

import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.scheduling.domain.model.NewInstallation;

public interface RegisterInstallationUseCase {

    InvitationCode register(NewInstallation installation);
}
