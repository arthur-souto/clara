package io.github.arthursouto.claraapi.application.port.in;

import io.github.arthursouto.claraapi.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.domain.model.AppointmentSearch;
import io.github.arthursouto.claraapi.domain.model.PageResult;
import io.github.arthursouto.claraapi.domain.model.ReportEntry;

import java.util.Map;

public interface SearchAppointmentsUseCase {

    PageResult<ReportEntry> search(AppointmentSearch search);

    /** How many appointments there are with each outcome, including the ones with none. */
    Map<AppointmentOutcome, Long> countByOutcome();
}
