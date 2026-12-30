package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.messaging.domain.model.ConfirmationRun;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.messaging.application.port.out.ConfirmationSchedule;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.messaging.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationStep;
import io.github.arthursouto.claraapi.scheduling.domain.model.Installation;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SendConfirmationsServiceTest {

    private static final InvitationCode CODE = new InvitationCode("abc");

    private final ConfirmationSchedule schedule = mock(ConfirmationSchedule.class);
    private final InstallationRepository installations = mock(InstallationRepository.class);
    private final MessageSender sender = mock(MessageSender.class);
    private final TransactionRunner transaction = new TransactionRunner() {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };

    @Test
    void asksForTheConfirmationOnItsOwn() {
        pendingConfirmation(InstallationStatus.PENDING, ConversationStep.NOT_STARTED);

        ConfirmationRun result = serviceAt("2026-12-28T12:00:00Z").run();

        assertThat(result).isEqualTo(new ConfirmationRun(1, 0, 0, 0));
        ArgumentCaptor<OutgoingMessage> message = ArgumentCaptor.forClass(OutgoingMessage.class);
        verify(sender).send(message.capture());
        assertThat(message.getValue().text().value()).startsWith("Olá, Ana!").contains("1. Sim");
        verify(installations).save(any(), eq(Movement.CONFIRMATION_SENT));
    }

    @Test
    void sendsNothingOutsideTheAllowedHours() {
        // 23:00 in São Paulo
        ConfirmationRun result = serviceAt("2026-12-29T02:00:00Z").run();

        assertThat(result.empty()).isTrue();
        verifyNoInteractions(schedule, sender);
    }

    @Test
    void sendsNothingWhenTheClaimIsRefused() {
        pendingConfirmation(InstallationStatus.PENDING, ConversationStep.NOT_STARTED);
        when(schedule.claimConfirmation(eq(CODE), any(), any())).thenReturn(false);

        serviceAt("2026-12-28T12:00:00Z").run();

        verifyNoInteractions(sender);
    }

    @Test
    void remindsWhoDidNotAnswer() {
        installation(InstallationStatus.PENDING, ConversationStep.AWAITING_CONFIRMATION);
        when(schedule.toRemind(any(), any())).thenReturn(List.of(CODE));
        when(schedule.claimReminder(eq(CODE), any())).thenReturn(true);

        assertThat(serviceAt("2026-12-28T12:00:00Z").run()).isEqualTo(new ConfirmationRun(0, 1, 0, 0));

        verify(installations).save(any(), eq(Movement.REMINDER_SENT));
    }

    @Test
    void marksAsUnansweredAfterTheReminder() {
        installation(InstallationStatus.PENDING, ConversationStep.AWAITING_CONFIRMATION);
        when(schedule.toGiveUp(any())).thenReturn(List.of(CODE));

        assertThat(serviceAt("2026-12-28T12:00:00Z").run()).isEqualTo(new ConfirmationRun(0, 0, 1, 0));

        ArgumentCaptor<Installation> saved = ArgumentCaptor.forClass(Installation.class);
        verify(installations).save(saved.capture(), eq(Movement.NO_ANSWER_MARKED));
        assertThat(saved.getValue().status()).isEqualTo(InstallationStatus.NO_ANSWER);
        assertThat(saved.getValue().confirm().status()).isEqualTo(InstallationStatus.CONFIRMED);
    }

    @Test
    void keepsAnAnswerThatArrivedInTheMeantime() {
        installation(InstallationStatus.CONFIRMED, ConversationStep.FINISHED);
        when(schedule.toGiveUp(any())).thenReturn(List.of(CODE));

        serviceAt("2026-12-28T12:00:00Z").run();

        verify(installations, never()).save(any(), any());
    }

    @Test
    void letsATemporaryFailureUndoTheTransaction() {
        pendingConfirmation(InstallationStatus.PENDING, ConversationStep.NOT_STARTED);
        doThrow(new MessageDeliveryException("down")).when(sender).send(any());

        assertThatThrownBy(() -> serviceAt("2026-12-28T12:00:00Z").run())
                .isInstanceOf(MessageDeliveryException.class);
    }

    @Test
    void countsARefusedMessageAndGoesOn() {
        pendingConfirmation(InstallationStatus.PENDING, ConversationStep.NOT_STARTED);
        doThrow(new MessageRejectedException("blocked")).when(sender).send(any());

        assertThat(serviceAt("2026-12-28T12:00:00Z").run()).isEqualTo(new ConfirmationRun(0, 0, 0, 1));
    }

    private void pendingConfirmation(InstallationStatus status, ConversationStep step) {
        installation(status, step);
        when(schedule.toConfirm(any())).thenReturn(List.of(CODE));
        when(schedule.claimConfirmation(eq(CODE), any(), any())).thenReturn(true);
    }

    private void installation(InstallationStatus status, ConversationStep step) {
        when(installations.findByCode(CODE)).thenReturn(Optional.of(new Installation(
                CODE, "Ana", LocalDate.of(2026, 12, 29), Shift.MORNING, new ChatId(5), status, step)));
    }

    private SendConfirmationsService serviceAt(String instant) {
        var settings = new SendConfirmationsService.Settings("Clara", Duration.ofMinutes(30),
                Duration.ofMinutes(30), LocalTime.of(8, 0), LocalTime.of(20, 0));
        return new SendConfirmationsService(schedule, installations, transaction, sender, settings,
                Clock.fixed(Instant.parse(instant), ZoneId.of("America/Sao_Paulo")),
                Recorders.into(new java.util.ArrayList<>()));
    }
}
