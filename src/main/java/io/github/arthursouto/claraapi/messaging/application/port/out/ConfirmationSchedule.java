package io.github.arthursouto.claraapi.messaging.application.port.out;

import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Which installations the bot still has to write to. Only customers with a linked chat who did not ask to be
 * left alone, and only while the confirmation is unanswered.
 */
public interface ConfirmationSchedule {

    /** Installations of today and tomorrow that have not been asked yet. */
    List<InvitationCode> toConfirm(LocalDate today);

    /**
     * Marks the confirmation as sent. False when it should not go now: already sent, already answered, or the
     * chat is busy with another installation, where the answer would be ambiguous.
     */
    boolean claimConfirmation(InvitationCode code, LocalDate today, Instant at);

    List<InvitationCode> toRemind(LocalDate today, Instant askedBefore);

    boolean claimReminder(InvitationCode code, Instant at);

    /** Installations still unanswered although reminded before the given instant. */
    List<InvitationCode> toGiveUp(Instant remindedBefore);
}
