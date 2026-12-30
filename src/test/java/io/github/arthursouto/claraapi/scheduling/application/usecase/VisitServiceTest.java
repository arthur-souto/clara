package io.github.arthursouto.claraapi.scheduling.application.usecase;

import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.scheduling.application.port.out.VisitLedger;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ForbiddenException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.scheduling.domain.model.VisitResult;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VisitServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);

    private final VisitLedger ledger = mock(VisitLedger.class);
    private final UserRepository users = mock(UserRepository.class);
    private final VisitService service =
            new VisitService(ledger, users, Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneOffset.UTC));

    @Test
    void recordsAVisitOfTodayAndTakesItBack() {
        when(ledger.datesOf(Set.of(1L))).thenReturn(Map.of(1L, TODAY));

        service.record(1, VisitResult.DONE);
        service.record(1, null);

        verify(ledger).record(Set.of(1L), VisitResult.DONE);
        verify(ledger).record(Set.of(1L), null);
    }

    @Test
    void refusesAVisitThatHasNotHappenedOrDoesNotExist() {
        when(ledger.datesOf(Set.of(1L))).thenReturn(Map.of(1L, TODAY.plusDays(1)));
        when(ledger.datesOf(Set.of(2L))).thenReturn(Map.of());

        assertThatThrownBy(() -> service.record(1, VisitResult.DONE)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.record(2, VisitResult.DONE)).isInstanceOf(ResourceNotFoundException.class);
        verify(ledger, never()).record(any(), any());
    }

    @Test
    void recordsNoneOfABatchWhenOneCannotBeRecorded() {
        Set<Long> batch = Set.of(1L, 2L);
        when(ledger.datesOf(batch)).thenReturn(Map.of(1L, TODAY, 2L, TODAY.plusDays(1)));

        assertThatThrownBy(() -> service.recordAll(batch, VisitResult.DONE))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.recordAll(Set.of(), VisitResult.DONE))
                .isInstanceOf(BusinessRuleException.class);
        verify(ledger, never()).record(any(), any());
    }

    @Test
    void letsOnlyAnAdministratorSetTheCost() {
        UUID somebody = UUID.randomUUID();
        when(users.findById(somebody)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setCostPerVisit(somebody, BigDecimal.TEN))
                .isInstanceOf(ForbiddenException.class);
        verify(ledger, never()).saveCostPerVisit(any());
    }
}
