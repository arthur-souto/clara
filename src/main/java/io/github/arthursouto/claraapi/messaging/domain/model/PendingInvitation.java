package io.github.arthursouto.claraapi.messaging.domain.model;

import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import java.time.LocalDate;

/** A visit still to be answered; {@code linked} says the customer already talks to the bot. */
public record PendingInvitation(
        String customerName, String phone, LocalDate date, Shift shift, InvitationCode code, boolean linked) {

    @Override
    public String toString() {
        return "PendingInvitation[date=" + date + ", shift=" + shift + "]";
    }
}
