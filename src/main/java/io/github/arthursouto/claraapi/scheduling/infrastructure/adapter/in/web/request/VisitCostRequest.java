package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.request;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record VisitCostRequest(@NotNull BigDecimal cost) {
}
