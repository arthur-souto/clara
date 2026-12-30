package io.github.arthursouto.claraapi.scheduling.application.usecase;

import io.github.arthursouto.claraapi.identity.application.usecase.Administrators;
import io.github.arthursouto.claraapi.scheduling.application.port.in.RecordVisitUseCase;
import io.github.arthursouto.claraapi.scheduling.application.port.in.SavingsUseCase;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.scheduling.application.port.out.VisitLedger;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.scheduling.domain.model.Savings;
import io.github.arthursouto.claraapi.scheduling.domain.model.VisitResult;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class VisitService implements RecordVisitUseCase, SavingsUseCase {

    static final int MAX_BATCH = 500;
    private static final BigDecimal MAX_COST = BigDecimal.valueOf(1_000_000);

    private final VisitLedger ledger;
    private final UserRepository users;
    private final Clock clock;

    public VisitService(VisitLedger ledger, UserRepository users, Clock clock) {
        this.ledger = ledger;
        this.users = users;
        this.clock = clock;
    }

    @Override
    public void record(long appointment, VisitResult result) {
        recordAll(Set.of(appointment), result);
    }

    @Override
    public void recordAll(Set<Long> appointments, VisitResult result) {
        if (appointments.isEmpty() || appointments.size() > MAX_BATCH) {
            throw new BusinessRuleException("Choose from 1 to " + MAX_BATCH + " visits");
        }
        // Everything is checked before anything is written, so a batch is never recorded by halves.
        Map<Long, LocalDate> dates = ledger.datesOf(appointments);
        if (dates.size() < appointments.size()) {
            throw new ResourceNotFoundException("Appointment not found");
        }
        LocalDate today = LocalDate.now(clock);
        if (result != null && dates.values().stream().anyMatch(date -> date.isAfter(today))) {
            throw new BusinessRuleException("The visit has not happened yet");
        }
        ledger.record(appointments, result);
    }

    @Override
    public Savings between(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessRuleException("The start date must not be after the end date");
        }
        return ledger.between(from, to);
    }

    @Override
    public void setCostPerVisit(UUID actor, BigDecimal cost) {
        Administrators.require(users, actor);
        if (cost == null || cost.signum() < 0 || cost.compareTo(MAX_COST) > 0) {
            throw new BusinessRuleException("The cost of a visit must be between 0 and " + MAX_COST);
        }
        ledger.saveCostPerVisit(cost);
    }
}
