package io.github.arthursouto.claraapi.scheduling.domain.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class FollowUpTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 27);

    @Test
    void getsMoreUrgentAsTheUnansweredVisitApproaches() {
        assertThat(FollowUp.of(AppointmentOutcome.PENDING, TODAY, TODAY)).contains(FollowUp.CONFIRM_BY_PHONE);
        assertThat(FollowUp.of(AppointmentOutcome.PENDING, TODAY.plusDays(1), TODAY)).contains(FollowUp.CHASE_ANSWER);
        assertThat(FollowUp.of(AppointmentOutcome.PENDING, TODAY.plusDays(2), TODAY))
                .contains(FollowUp.WAIT_FOR_ANSWER);
    }

    @Test
    void asksForACallWhenWhoDidNotAnswerIsVisitedToday() {
        assertThat(FollowUp.of(AppointmentOutcome.NO_ANSWER, TODAY, TODAY)).contains(FollowUp.CONFIRM_BY_PHONE);
        assertThat(FollowUp.of(AppointmentOutcome.NO_ANSWER, TODAY.plusDays(1), TODAY))
                .contains(FollowUp.CHASE_ANSWER);
    }

    @Test
    void asksNothingForAConfirmedVisit() {
        assertThat(FollowUp.of(AppointmentOutcome.CONFIRMED, TODAY, TODAY)).isEmpty();
    }
}
