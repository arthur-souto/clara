package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.out.AttendanceQueue;
import io.github.arthursouto.claraapi.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.domain.model.Installation;
import io.github.arthursouto.claraapi.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.Movement;
import io.github.arthursouto.claraapi.domain.model.Reschedule;
import io.github.arthursouto.claraapi.domain.model.Resolution;
import io.github.arthursouto.claraapi.domain.model.Shift;
import io.github.arthursouto.claraapi.domain.model.ConversationStep;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AttendanceServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 30);
    private static final InvitationCode CODE = new InvitationCode("abc");

    private final AttendanceQueue queue = mock(AttendanceQueue.class);
    private final InstallationRepository installations = mock(InstallationRepository.class);
    private final AttendanceService service = new AttendanceService(queue, installations, new TransactionRunner() {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    }, Clock.fixed(Instant.parse("2026-12-30T12:00:00Z"), ZoneOffset.UTC));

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

    private Installation saved() {
        var installation = ArgumentCaptor.forClass(Installation.class);
        verify(installations).save(installation.capture(), eq(Movement.ATTENDED));
        return installation.getValue();
    }
}
