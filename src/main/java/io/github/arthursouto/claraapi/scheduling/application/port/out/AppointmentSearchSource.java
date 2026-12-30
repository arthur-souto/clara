package io.github.arthursouto.claraapi.scheduling.application.port.out;

import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentSearch;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;

import java.util.Map;

/** Filters, pages and counts where the data is, so that only what was asked for is read. */
public interface AppointmentSearchSource {

    PageResult<ReportEntry> search(AppointmentSearch search);

    /** Only the outcomes that have at least one appointment. */
    Map<AppointmentOutcome, Long> countByOutcome();
}
