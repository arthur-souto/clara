package io.github.arthursouto.claraapi.scheduling.application.port.out;

import io.github.arthursouto.claraapi.scheduling.domain.model.Savings;
import io.github.arthursouto.claraapi.scheduling.domain.model.VisitResult;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

public interface VisitLedger {

    /** The dates of the visits that exist among these. */
    Map<Long, LocalDate> datesOf(Set<Long> appointments);

    void record(Set<Long> appointments, VisitResult result);

    Savings between(LocalDate from, LocalDate to);

    void saveCostPerVisit(BigDecimal cost);
}
