package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.in.web.request;

import io.github.arthursouto.claraapi.scheduling.domain.model.Dispatch;
import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportFilter;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.Set;

/** The query parameters shared by the listing and the spreadsheet. */
public record AppointmentFilterRequest(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        Set<AppointmentOutcome> outcome,
        Shift shift,
        String q,
        Boolean linked,
        Boolean testCustomer,
        Boolean hideReplaced,
        Dispatch dispatch) {

    public ReportFilter toFilter() {
        return new ReportFilter(from, to, outcome, shift, q, linked, testCustomer, Boolean.TRUE.equals(hideReplaced), dispatch);
    }
}
