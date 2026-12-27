package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.domain.model.ReportEntry;
import io.github.arthursouto.claraapi.domain.model.ReportFilter;
import io.github.arthursouto.claraapi.domain.model.Shift;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExportAppointmentsServiceTest {

    private final List<ReportEntry> written = new ArrayList<>();

    @Test
    void keepsOnlyTheRequestedOutcome() {
        ExportAppointmentsService service = new ExportAppointmentsService(
                (from, to) -> List.of(entry(1, AppointmentOutcome.CONFIRMED), entry(2, AppointmentOutcome.PENDING)),
                (entries, filter) -> {
                    written.addAll(entries);
                    return new byte[0];
                });

        service.export(new ReportFilter(null, null, AppointmentOutcome.PENDING));

        assertThat(written).extracting(ReportEntry::number).containsExactly(2L);
    }

    @Test
    void tellsARescheduleRequestFromAMessageNotUnderstood() {
        assertThat(AppointmentOutcome.of(InstallationStatus.IN_SERVICE, true))
                .isEqualTo(AppointmentOutcome.RESCHEDULE_REQUESTED);
        assertThat(AppointmentOutcome.of(InstallationStatus.IN_SERVICE, false))
                .isEqualTo(AppointmentOutcome.IN_SERVICE);
    }

    @Test
    void refusesAReportTooBigToBuild() {
        List<ReportEntry> tooMany = java.util.Collections.nCopies(
                ExportAppointmentsService.MAX_ROWS + 1, entry(1, AppointmentOutcome.PENDING));
        ExportAppointmentsService service = new ExportAppointmentsService(
                (from, to) -> tooMany, (entries, filter) -> new byte[0]);

        assertThatThrownBy(() -> service.export(new ReportFilter(null, null, null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsAnInvertedPeriod() {
        LocalDate day = LocalDate.of(2026, 12, 29);

        assertThatThrownBy(() -> new ReportFilter(day, day.minusDays(1), null))
                .isInstanceOf(BusinessRuleException.class);
    }

    private static ReportEntry entry(long number, AppointmentOutcome outcome) {
        return new ReportEntry(number, "Ana", "1", "Rua 1", LocalDate.of(2026, 12, 29), Shift.MORNING,
                outcome, null, null, null, null);
    }
}
