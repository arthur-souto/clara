package io.github.arthursouto.claraapi.reporting.application.port.in;

import io.github.arthursouto.claraapi.scheduling.domain.model.ReportFilter;

public interface ExportAppointmentsUseCase {

    /** The report as a spreadsheet file. */
    byte[] export(ReportFilter filter);
}
