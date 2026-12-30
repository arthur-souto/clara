package io.github.arthursouto.claraapi.scheduling.application.port.in;

import io.github.arthursouto.claraapi.scheduling.domain.model.Savings;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public interface SavingsUseCase {

    /** By the date of the visit; a null side is open. */
    Savings between(LocalDate from, LocalDate to);

    /** Only an administrator. */
    void setCostPerVisit(UUID actor, BigDecimal cost);
}
