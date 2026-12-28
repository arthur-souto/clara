package io.github.arthursouto.claraapi.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ChecklistTest {

    @Test
    void sendsAConfirmedVisitToACallOnlyWhenThereIsAProblemToSolve() {
        assertThat(Checklist.NONE.blocked()).isFalse();
        assertThat(new Checklist(true, true, true, PhotoStatus.APPROVED, false, null, null).blocked()).isFalse();
        assertThat(new Checklist(true, false, null, null, false, null, null).blocked()).isTrue();
        assertThat(new Checklist(true, true, true, PhotoStatus.PENDING, false, null, null).blocked()).isTrue();
        assertThat(new Checklist(null, null, null, null, true, null, null).blocked()).isTrue();
        assertThat(new Checklist(null, null, null, null, false, false, "Rua B").blocked()).isTrue();
        assertThat(Dispatch.of(AppointmentOutcome.CONFIRMED, true)).isEqualTo(Dispatch.CALL);
        assertThat(Dispatch.of(AppointmentOutcome.CANCELLATION_REQUESTED, true)).isEqualTo(Dispatch.STAY);
    }
}
