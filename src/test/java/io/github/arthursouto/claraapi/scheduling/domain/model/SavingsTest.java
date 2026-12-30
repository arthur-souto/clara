package io.github.arthursouto.claraapi.scheduling.domain.model;

import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class SavingsTest {

    @Test
    void valuesTheVisitsAvoidedAndLost() {
        Savings savings = new Savings(
                3,
                Map.of(VisitResult.DONE, 7L, VisitResult.CUSTOMER_ABSENT, 2L, VisitResult.OTHER, 1L),
                new BigDecimal("120.50"));

        assertThat(savings.lost()).isEqualTo(3);
        assertThat(savings.lossRate()).isEqualByComparingTo("30");
        assertThat(savings.avoidedCost()).isEqualByComparingTo("361.50");
        assertThat(savings.lostCost()).isEqualByComparingTo("361.50");
    }

    @Test
    void claimsNothingWithoutACostOrAResult() {
        Savings savings = new Savings(3, Map.of(), null);

        assertThat(savings.avoidedCost()).isNull();
        assertThat(savings.lossRate()).isNull();
    }
}
