package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.NewInstallation;

public interface InstallationRegistry {

    void register(NewInstallation installation, InvitationCode code);
}
