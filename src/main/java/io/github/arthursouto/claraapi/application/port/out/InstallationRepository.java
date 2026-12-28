package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.Location;
import io.github.arthursouto.claraapi.domain.model.Appointment;
import java.util.List;
import io.github.arthursouto.claraapi.domain.model.ChatId;
import io.github.arthursouto.claraapi.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.domain.model.Installation;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.Movement;
import io.github.arthursouto.claraapi.domain.model.Reschedule;

import java.util.Optional;

public interface InstallationRepository {

    Optional<Installation> findByCode(InvitationCode code);

    /** The installation of this chat whose conversation is still open, locked until the transaction ends. */
    Optional<Installation> findActiveByChat(ChatId chatId);

    /** Saves the installation and appends the movement to its history. */
    void save(Installation installation, Movement movement);

    /** Every installation of the customer of this chat, the latest date first. */
    List<Appointment> findAllByChat(ChatId chatId);

    /** An installation of this chat by its number, locked until the transaction ends. */
    Optional<Installation> findByNumber(ChatId chatId, long number);

    /**
     * Registers, for the same customer, the installation that replaces a rescheduled one. It starts unanswered,
     * so it shows on the new date and is confirmed like any other.
     */
    void scheduleAgain(InvitationCode original, InvitationCode code, Reschedule when);

    /** Whether the customer already said where they are, so it is not asked again. */
    boolean knowsPlace(InvitationCode code);

    void saveLocation(InvitationCode code, Location location);

    void saveLandmark(InvitationCode code, String landmark);

    void recordAnswer(InvitationCode code, CustomerAnswer answer);
}
