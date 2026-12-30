package io.github.arthursouto.claraapi.scheduling.application.port.out;

import io.github.arthursouto.claraapi.scheduling.domain.model.Check;
import io.github.arthursouto.claraapi.scheduling.domain.model.Location;
import io.github.arthursouto.claraapi.scheduling.domain.model.Appointment;
import java.time.LocalDate;
import java.util.List;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.scheduling.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.scheduling.domain.model.Installation;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.scheduling.domain.model.Reschedule;

import java.util.Optional;

public interface InstallationRepository {

    Optional<Installation> findByCode(InvitationCode code);

    /** Whether a person already wrote to the customer about this installation. */
    default boolean attendantReplied(InvitationCode code) {
        return false;
    }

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

    /** The registered address of the customer, when there is one. */
    Optional<String> addressOf(InvitationCode code);

    /** A wrong address also forgets the location kept for the customer. */
    void saveAddressAnswer(InvitationCode code, boolean right);

    void saveNewAddress(InvitationCode code, String address);

    void saveLocation(InvitationCode code, Location location);

    void saveLandmark(InvitationCode code, String landmark);

    void saveCheck(InvitationCode code, Check check, boolean answer);

    /** The photo stays with the channel; only its identifier is kept, waiting for somebody to look at it. */
    void savePhoto(InvitationCode code, String photoId);

    void recordAnswer(InvitationCode code, CustomerAnswer answer);

    /** Numbers of the confirmed visits of this chat from {@code today} on that have no result yet. */
    List<Long> confirmedVisitsAhead(ChatId chatId, LocalDate today);

    /** Number of the nearest visit of this chat from {@code today} on that was not answered yet. */
    Optional<Long> nextPendingVisit(ChatId chatId, LocalDate today);
}
