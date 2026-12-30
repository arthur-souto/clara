package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.messaging.application.port.out.AttendanceQueue;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.messaging.application.port.out.ConversationArchive;
import io.github.arthursouto.claraapi.messaging.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.messaging.application.port.out.PhotoSource;
import io.github.arthursouto.claraapi.messaging.domain.model.AttendanceContact;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.scheduling.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.scheduling.domain.model.Installation;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.scheduling.domain.model.Reschedule;
import io.github.arthursouto.claraapi.messaging.domain.model.Resolution;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationStep;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AttendanceServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 30);
    private static final InvitationCode CODE = new InvitationCode("abc");
    private static final Instant NOW = Instant.parse("2026-12-30T12:00:00Z");
    private static final ChatId CHAT = new ChatId(Channel.WHATSAPP, 555188887777L);

    private final AttendanceQueue queue = mock(AttendanceQueue.class);
    private final InstallationRepository installations = mock(InstallationRepository.class);
    private final MessageSender sender = mock(MessageSender.class);
    private final ConversationArchive archive = mock(ConversationArchive.class);
    private final AttendanceService service = new AttendanceService(queue, installations, new TransactionRunner() {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    }, Clock.fixed(NOW, ZoneOffset.UTC), sender, new SessionRecorder(
            archive, mock(PhotoSource.class), Clock.fixed(NOW, ZoneOffset.UTC)));

    @BeforeEach
    void waiting() {
        when(queue.lockWaiting(7)).thenReturn(Optional.of(CODE));
        when(installations.findByCode(CODE)).thenReturn(Optional.of(new Installation(CODE, "Ana", TODAY,
                Shift.MORNING, null, InstallationStatus.IN_SERVICE, ConversationStep.FINISHED)));
    }

    @Test
    void confirmsTheVisit() {
        service.resolve(7, new Resolution(Resolution.Type.CONFIRMED, null, null, null));

        assertThat(saved().status()).isEqualTo(InstallationStatus.CONFIRMED);
        verify(installations).recordAnswer(CODE, CustomerAnswer.confirmed());
    }

    @Test
    void schedulesTheNewDay() {
        LocalDate day = TODAY.plusDays(3);

        service.resolve(7, new Resolution(Resolution.Type.RESCHEDULED, "viagem", day, Shift.AFTERNOON));

        assertThat(saved().status()).isEqualTo(InstallationStatus.RESCHEDULE_REQUESTED);
        verify(installations).scheduleAgain(eq(CODE), any(), eq(new Reschedule(day, Shift.AFTERNOON)));
    }

    @Test
    void refusesADayThatPassed() {
        var resolution = new Resolution(Resolution.Type.RESCHEDULED, "viagem", TODAY.minusDays(1), Shift.MORNING);

        assertThatThrownBy(() -> service.resolve(7, resolution)).isInstanceOf(BusinessRuleException.class);
        verifyNoInteractions(installations);
    }

    @Test
    void asksTheReasonOfACancellation() {
        assertThatThrownBy(() -> new Resolution(Resolution.Type.CANCELLED, " ", null, null))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void doesNotCloseWhatNobodyIsWaitingFor() {
        var resolution = new Resolution(Resolution.Type.CONFIRMED, null, null, null);

        assertThatThrownBy(() -> service.resolve(8, resolution)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void sendsWhatThePersonWroteAndKeepsIt() {
        when(queue.contact(7)).thenReturn(Optional.of(new AttendanceContact(CODE, CHAT, NOW.minusSeconds(60))));
        when(sender.send(any())).thenReturn(Optional.of("wamid.1"));

        service.reply(7, " Oi, Ana! ");

        verify(sender).send(new OutgoingMessage(CHAT, new MessageText("Oi, Ana!")));
        verify(archive).keep(eq(CODE), any(), eq("wamid.1"));
        verify(queue).markReplied(7);
    }

    @Test
    void doesNotWriteOnWhatsappAfterADayOfSilence() {
        when(queue.contact(7)).thenReturn(Optional.of(new AttendanceContact(CODE, CHAT, NOW.minusSeconds(86_400))));

        assertThatThrownBy(() -> service.reply(7, "Oi")).isInstanceOf(BusinessRuleException.class);
        verifyNoInteractions(sender);
    }

    @Test
    void keepsAMessageThatWasNotDelivered() {
        when(queue.contact(7)).thenReturn(Optional.of(new AttendanceContact(CODE, CHAT, NOW)));
        when(sender.send(any())).thenThrow(new MessageRejectedException("no"));

        assertThatThrownBy(() -> service.reply(7, "Oi")).isInstanceOf(BusinessRuleException.class);
        verify(archive).keep(eq(CODE), argThat(message -> !message.delivered()));
        verify(queue, never()).markReplied(7);
    }

    private Installation saved() {
        var installation = ArgumentCaptor.forClass(Installation.class);
        verify(installations).save(installation.capture(), eq(Movement.ATTENDED));
        return installation.getValue();
    }
}
