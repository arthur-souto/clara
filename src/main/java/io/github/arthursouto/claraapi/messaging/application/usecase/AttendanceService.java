package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.messaging.application.port.in.AttendanceUseCase;
import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;
import io.github.arthursouto.claraapi.messaging.domain.model.AttendanceContact;
import io.github.arthursouto.claraapi.messaging.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.port.out.AttendanceQueue;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.messaging.domain.model.Attendance;
import io.github.arthursouto.claraapi.scheduling.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.scheduling.domain.model.Installation;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.scheduling.domain.model.RequestedDay;
import io.github.arthursouto.claraapi.scheduling.domain.model.Reschedule;
import io.github.arthursouto.claraapi.messaging.domain.model.Resolution;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public class AttendanceService implements AttendanceUseCase {

    private final AttendanceQueue queue;
    private final InstallationRepository installations;
    private final TransactionRunner transaction;
    private final Clock clock;
    private final MessageSender messageSender;
    private final SessionRecorder recorder;

    public AttendanceService(AttendanceQueue queue, InstallationRepository installations,
            TransactionRunner transaction, Clock clock, MessageSender messageSender, SessionRecorder recorder) {
        this.messageSender = messageSender;
        this.recorder = recorder;
        this.queue = queue;
        this.installations = installations;
        this.transaction = transaction;
        this.clock = clock;
    }

    @Override
    public PageResult<Attendance> waiting(PageQuery page) {
        return queue.waiting(page);
    }

    @Override
    public void reply(long number, String text) {
        MessageText message = new MessageText(text == null ? null : text.strip());
        AttendanceContact contact = queue.contact(number)
                .orElseThrow(() -> new ResourceNotFoundException("Nobody is waiting with this number"));
        if (!contact.reachableAt(clock.instant())) {
            throw new BusinessRuleException("The customer last wrote more than 24 hours ago");
        }
        boolean delivered = false;
        Optional<String> sentAs = Optional.empty();
        try {
            sentAs = messageSender.send(new OutgoingMessage(contact.chatId(), message));
            delivered = true;
        } catch (MessageDeliveryException | MessageRejectedException exception) {
            throw new BusinessRuleException("The message was not delivered");
        } finally {
            recorder.sent(contact.code(), contact.chatId().channel(), message.value(), delivered, sentAs);
        }
        queue.markReplied(number);
    }

    @Override
    public void resolve(long number, Resolution resolution) {
        if (resolution.type() == Resolution.Type.RESCHEDULED) {
            requireBookable(resolution.newDate());
        }
        transaction.execute(() -> {
            Installation waiting = queue.lockWaiting(number)
                    .flatMap(installations::findByCode)
                    .orElseThrow(() -> new ResourceNotFoundException("Nobody is waiting with this number"));
            switch (resolution.type()) {
                case CONFIRMED -> {
                    installations.save(waiting.confirmedByAttendant(), Movement.ATTENDED);
                    installations.recordAnswer(waiting.code(), CustomerAnswer.confirmed());
                }
                case CANCELLED -> {
                    installations.save(waiting.cancelledByAttendant(), Movement.ATTENDED);
                    installations.recordAnswer(
                            waiting.code(), CustomerAnswer.cancelled(new MessageText(resolution.note())));
                }
                case RESCHEDULED -> {
                    Reschedule when = new Reschedule(resolution.newDate(), resolution.newShift());
                    installations.save(waiting.rescheduledByAttendant(when), Movement.ATTENDED);
                    installations.recordAnswer(
                            waiting.code(), CustomerAnswer.rescheduled(when, new MessageText(resolution.note())));
                    InvitationCode code = new InvitationCode(UUID.randomUUID().toString().replace("-", ""));
                    installations.scheduleAgain(waiting.code(), code, when);
                }
            }
            return number;
        });
    }

    private void requireBookable(LocalDate day) {
        LocalDate today = LocalDate.now(clock);
        if (day.isBefore(today) || day.isAfter(today.plusDays(RequestedDay.MAX_DAYS_AHEAD))) {
            throw new BusinessRuleException(
                    "The new day must be between today and " + RequestedDay.MAX_DAYS_AHEAD + " days ahead");
        }
    }
}
