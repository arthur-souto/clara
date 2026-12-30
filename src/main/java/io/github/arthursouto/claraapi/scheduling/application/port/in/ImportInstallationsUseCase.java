package io.github.arthursouto.claraapi.scheduling.application.port.in;

import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationImportResult;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import java.util.UUID;
import java.util.function.Function;

public interface ImportInstallationsUseCase {

    byte[] template(UUID actor);

    InstallationImportResult importFile(UUID actor, byte[] file);

    /** A spreadsheet with the invitation link of each visit still to be answered. */
    byte[] invitations(UUID actor, Function<InvitationCode, String> link);
}
