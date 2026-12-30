package io.github.arthursouto.claraapi.scheduling.application.port.out;

import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationRow;
import io.github.arthursouto.claraapi.messaging.domain.model.PendingInvitation;
import java.util.List;
import java.util.function.Function;

public interface InstallationSpreadsheet {

    /** An empty file with the titles the import expects. */
    byte[] template();

    /** Fails with {@code ImportRejectedException} when the file cannot be understood. */
    List<InstallationRow> read(byte[] file);

    byte[] writeInvitations(List<PendingInvitation> invitations, Function<PendingInvitation, String> link);
}
