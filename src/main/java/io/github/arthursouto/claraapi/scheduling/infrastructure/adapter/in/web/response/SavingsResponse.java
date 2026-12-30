package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.response;

import io.github.arthursouto.claraapi.scheduling.domain.model.Savings;
import io.github.arthursouto.claraapi.scheduling.domain.model.VisitResult;
import java.math.BigDecimal;
import java.util.Map;

public record SavingsResponse(
        long avoided,
        long done,
        long lost,
        Map<VisitResult, Long> results,
        BigDecimal lossRate,
        BigDecimal costPerVisit,
        BigDecimal avoidedCost,
        BigDecimal lostCost) {

    public static SavingsResponse of(Savings savings) {
        return new SavingsResponse(savings.avoided(), savings.done(), savings.lost(), savings.results(),
                savings.lossRate(), savings.costPerVisit(), savings.avoidedCost(), savings.lostCost());
    }
}
