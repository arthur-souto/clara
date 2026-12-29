package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.PendingInvitation;
import io.github.arthursouto.claraapi.domain.model.Shift;
import java.time.LocalDate;
import java.util.List;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.NewInstallation;

public interface InstallationRegistry {

    void register(NewInstallation installation, InvitationCode code);

    boolean isRegistered(String phone, LocalDate date, Shift shift);

    /** Unanswered visits from {@code from} on, in order, except of customers not to be contacted. */
    List<PendingInvitation> pendingInvitations(LocalDate from);
}
