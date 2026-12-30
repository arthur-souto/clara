package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.messaging.domain.model.ConfirmationRun;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.messaging.application.port.in.SendConfirmationsUseCase;
import io.github.arthursouto.claraapi.messaging.application.port.out.ConfirmationSchedule;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.messaging.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.scheduling.domain.model.Installation;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Each message is sent inside the transaction that marks it as sent: if the delivery fails, the mark is undone
 * and the next run tries again. A message the channel refuses for good keeps the mark, so the installation
 * still ends as unanswered and someone calls the customer.
 */
public class SendConfirmationsService implements SendConfirmationsUseCase {

    private static final String REMINDER = "Só passando para lembrar.\n\n";

    private final ConfirmationSchedule schedule;
    private final InstallationRepository installations;
    private final TransactionRunner transaction;
    private final MessageSender messageSender;
    private final Settings settings;
    private final Clock clock;
    private final SessionRecorder recorder;

    public SendConfirmationsService(
            ConfirmationSchedule schedule,
            InstallationRepository installations,
            TransactionRunner transaction,
            MessageSender messageSender,
            Settings settings,
            Clock clock,
            SessionRecorder recorder) {
        this.schedule = schedule;
        this.installations = installations;
        this.transaction = transaction;
        this.messageSender = messageSender;
        this.settings = settings;
        this.clock = clock;
        this.recorder = recorder;
    }

    /** Messages only go out between {@code from} and {@code until}, so nobody is woken up. */
    public record Settings(
            String companyName, Duration reminderAfter, Duration noAnswerAfter, LocalTime from, LocalTime until) {
    }

    private enum Delivery {
        SENT, REJECTED, SKIPPED
    }

    @Override
    public ConfirmationRun run() {
        LocalTime time = LocalTime.now(clock);
        if (time.isBefore(settings.from()) || !time.isBefore(settings.until())) {
            return new ConfirmationRun(0, 0, 0, 0);
        }
        LocalDate today = LocalDate.now(clock);
        Instant now = clock.instant();
        int confirmations = 0;
        int reminders = 0;
        int unanswered = 0;
        int rejected = 0;

        // Listed before anything is sent, so that nothing moves two stages in the same run.
        var toGiveUp = schedule.toGiveUp(now.minus(settings.noAnswerAfter()));
        var toRemind = schedule.toRemind(today, now.minus(settings.reminderAfter()));

        for (InvitationCode code : toGiveUp) {
            if (giveUp(code)) {
                unanswered++;
            }
        }
        for (InvitationCode code : toRemind) {
            Delivery delivery = transaction.execute(() -> schedule.claimReminder(code, now)
                    ? deliver(code, REMINDER, Movement.REMINDER_SENT)
                    : Delivery.SKIPPED);
            reminders += delivery == Delivery.SENT ? 1 : 0;
            rejected += delivery == Delivery.REJECTED ? 1 : 0;
        }
        for (InvitationCode code : schedule.toConfirm(today)) {
            Delivery delivery = transaction.execute(() -> schedule.claimConfirmation(code, today, now)
                    ? deliver(code, "", Movement.CONFIRMATION_SENT)
                    : Delivery.SKIPPED);
            confirmations += delivery == Delivery.SENT ? 1 : 0;
            rejected += delivery == Delivery.REJECTED ? 1 : 0;
        }
        return new ConfirmationRun(confirmations, reminders, unanswered, rejected);
    }

    private Delivery deliver(InvitationCode code, String prefix, Movement movement) {
        Installation installation = installations.findByCode(code).orElse(null);
        if (installation == null || installation.chatId() == null || !installation.awaitingAnswer()) {
            return Delivery.SKIPPED;
        }
        Installation asked = installation.askConfirmation();
        // Saving makes it the installation that the next "1", "2" or "3" refers to.
        installations.save(asked, movement);
        String text = prefix + ConversationMessages.question(asked, settings.companyName());
        try {
            var id = messageSender.send(new OutgoingMessage(asked.chatId(), new MessageText(text)));
            recorder.sent(code, asked.chatId().channel(), text, true, id);
            return Delivery.SENT;
        } catch (MessageRejectedException exception) {
            recorder.sent(code, asked.chatId().channel(), text, false);
            return Delivery.REJECTED;
        }
    }

    private boolean giveUp(InvitationCode code) {
        return transaction.execute(() -> {
            // Read again under the lock: the answer may have just arrived.
            Installation installation = installations.findByCode(code).orElse(null);
            if (installation == null || !installation.awaitingAnswer()) {
                return false;
            }
            installations.save(installation.markUnanswered(), Movement.NO_ANSWER_MARKED);
            return true;
        });
    }
}
