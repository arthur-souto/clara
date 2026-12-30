package io.github.arthursouto.claraapi.scheduling.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.Map;

/**
 * What the confirmations spared in a period.
 *
 * @param avoided       visits called off or moved by the customer before the technician left
 * @param results       how the visits with a recorded result ended
 * @param costPerVisit  null while the company has not said what a visit costs
 */
public record Savings(long avoided, Map<VisitResult, Long> results, BigDecimal costPerVisit) {

    public Savings {
        Map<VisitResult, Long> all = new EnumMap<>(VisitResult.class);
        for (VisitResult result : VisitResult.values()) {
            all.put(result, results.getOrDefault(result, 0L));
        }
        results = all;
    }

    public long done() {
        return results.get(VisitResult.DONE);
    }

    public long lost() {
        return results.entrySet().stream()
                .filter(entry -> entry.getKey().lost())
                .mapToLong(Map.Entry::getValue)
                .sum();
    }

    /** The share of the trips made that were wasted, from 0 to 100. Null before any result is recorded. */
    public BigDecimal lossRate() {
        long made = done() + lost();
        return made == 0 ? null
                : BigDecimal.valueOf(lost() * 100).divide(BigDecimal.valueOf(made), 1, RoundingMode.HALF_UP);
    }

    /** An estimate: not every visit called off would certainly have been made and lost. */
    public BigDecimal avoidedCost() {
        return cost(avoided);
    }

    public BigDecimal lostCost() {
        return cost(lost());
    }

    private BigDecimal cost(long visits) {
        return costPerVisit == null ? null : costPerVisit.multiply(BigDecimal.valueOf(visits));
    }
}
